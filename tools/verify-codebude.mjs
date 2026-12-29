// Import the real release zip into the local Codebude IDE, play a short smoke
// sequence, and save title/build/wave screenshots. No Codebude rebuild is needed.
import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, "..");
const codebude = process.env.CODEBUDE_DIR ?? path.join(process.env.HOME, "Sources/openpatch/codebude");
const require = createRequire(path.join(codebude, "package.json"));
const { chromium } = require("playwright-core");

const zips = fs.existsSync(path.join(root, "dist"))
  ? fs.readdirSync(path.join(root, "dist")).filter(f => f.endsWith(".zip")).sort()
  : [];
const zip = process.argv[2] ?? (zips.length ? path.join(root, "dist", zips.at(-1)) : null);
if (!zip || !fs.existsSync(zip)) throw new Error("No release zip; run tools/release.sh first");
const ide = path.join(codebude, "packages/ide/dist");
if (!fs.existsSync(path.join(ide, "standalone/codebude-ide.js"))) {
  throw new Error(`No built Codebude IDE at ${ide}`);
}

const types = { ".js": "text/javascript", ".mjs": "text/javascript", ".wasm": "application/wasm",
  ".json": "application/json", ".png": "image/png", ".html": "text/html", ".css": "text/css",
  ".svg": "image/svg+xml", ".txt": "text/plain", ".ttf": "font/ttf", ".ogg": "audio/ogg" };
const server = http.createServer((req, res) => {
  const url = decodeURIComponent(new URL(req.url, "http://x").pathname);
  if (url === "/") {
    res.writeHead(200, { "content-type": "text/html" });
    res.end("<!doctype html><html><body></body></html>");
    return;
  }
  if (url === "/virus-defend.zip") {
    res.writeHead(200, { "content-type": "application/zip" });
    fs.createReadStream(zip).pipe(res);
    return;
  }
  if (url.startsWith("/ide/")) {
    const file = path.join(ide, url.slice("/ide/".length));
    if (file.startsWith(ide + path.sep) && fs.existsSync(file) && fs.statSync(file).isFile()) {
      res.writeHead(200, { "content-type": types[path.extname(file)] ?? "application/octet-stream" });
      fs.createReadStream(file).pipe(res);
      return;
    }
  }
  res.writeHead(404).end("not found");
});
await new Promise(resolve => server.listen(0, "127.0.0.1", resolve));
const base = `http://127.0.0.1:${server.address().port}`;
console.log(`zip: ${zip}\nide: ${ide}\nserver: ${base}`);

const browser = await chromium.launch({ args: ["--use-angle=vulkan", "--enable-features=Vulkan",
  "--ignore-gpu-blocklist", "--enable-gpu", "--autoplay-policy=no-user-gesture-required"] });
const problems = [];
let failed = false;
try {
  const page = await browser.newPage({ viewport: { width: 1100, height: 760 } });
  page.on("pageerror", error => problems.push(`pageerror: ${error.message}`));
  page.on("console", message => {
    const text = message.text();
    if (message.type() === "error") problems.push(`console: ${text}`);
    if (text.includes("Codebude does not have these parts of Java yet")) problems.push(`compatibility: ${text}`);
  });

  await page.goto(base + "/");
  const imported = await page.evaluate(async () => {
    const mod = await import("/ide/standalone/codebude-ide.js");
    const project = await mod.readProject(await (await fetch("/virus-defend.zip")).blob());
    if (!project) return { ok: false };
    document.body.innerHTML = "";
    const element = document.createElement("codebude-ide");
    element.setAttribute("libraries", "scratch");
    element.setAttribute("lang", "en");
    element.style.height = "700px";
    document.body.append(element);
    element.open(project);
    window.__ide = element;
    return { ok: true, files: Object.keys(project.files).length, assets: Object.keys(project.assets).length };
  });
  console.log("import:", JSON.stringify(imported));
  if (!imported.ok) throw new Error("Codebude could not read the release zip");

  await page.waitForFunction(() => window.__ide?.state?.ready, null, { timeout: 60000 });
  const initialFile = await page.evaluate(() => {
    const initial = window.__ide.cursor?.file;
    window.__ide.showFile("virusdefend/Main.java");
    window.__runError = null;
    window.__ide.run().catch(error => { window.__runError = String(error?.stack ?? error); });
    return initial;
  });
  console.log("initial:", initialFile);
  if (initialFile !== "virusdefend/Main.java") {
    problems.push(`Default entry point was ${initialFile}, not virusdefend/Main.java`);
  }

  const started = Date.now();
  let canvas = false;
  while (Date.now() - started < 240000) {
    await page.waitForTimeout(4000);
    const state = await page.evaluate(() => {
      const st = window.__ide.state;
      return { busy: st.busy, running: st.running, errors: st.errors, status: st.status,
        console: (st.console ?? "").slice(-1000), runError: window.__runError,
        canvas: !!window.__ide.shadowRoot?.querySelector("#stage canvas") };
    });
    console.log(`[${((Date.now() - started) / 1000).toFixed(0)}s]`, JSON.stringify({
      busy: state.busy, running: state.running, errors: state.errors, canvas: state.canvas }));
    if (state.runError) throw new Error(state.runError);
    if (state.canvas && state.running) { canvas = true; break; }
    if (state.errors > 0 && !state.busy) throw new Error(`Compile errors: ${state.console}`);
  }
  if (!canvas) throw new Error("The game canvas did not start");
  await page.waitForTimeout(5000);

  async function shot(name) {
    const target = path.join(root, "dist", name);
    await page.screenshot({ path: target });
    console.log("screenshot:", target);
    return fs.readFileSync(target);
  }
  async function clickGame(x, y) {
    const box = await page.evaluate(() => {
      const canvas = window.__ide.shadowRoot?.querySelector("#stage canvas");
      if (!canvas) return null;
      const r = canvas.getBoundingClientRect();
      return { x: r.x, y: r.y, width: r.width, height: r.height };
    });
    if (!box) throw new Error("No stage canvas for input");
    await page.mouse.click(box.x + x / 640 * box.width, box.y + y / 360 * box.height);
  }

  const title = await shot("verify-codebude-title.png");
  await page.waitForTimeout(450);
  const titleWalk = await shot("verify-codebude-title-walk.png");
  await clickGame(320, 190); // Start button in the title screen.
  await page.waitForTimeout(2500);
  const build = await shot("verify-codebude-build.png");
  await clickGame(64, 116);  // Socket 0: default Pulse turret.
  await page.waitForTimeout(400);
  await clickGame(176, 145); // Socket 1: second Pulse turret.
  await page.waitForTimeout(400);
  await page.keyboard.press("Space");
  await page.waitForTimeout(9000);
  const wave = await shot("verify-codebude-wave.png");

  const finalState = await page.evaluate(() => {
    const st = window.__ide.state;
    return { running: st.running, errors: st.errors, frames: st.frames,
      console: (st.console ?? "").slice(-1800), runError: window.__runError };
  });
  console.log("final:", JSON.stringify(finalState, null, 2));
  if (finalState.runError || finalState.errors > 0) problems.push("Codebude reported a run/compile error");
  if (/Error in |Exception|The game has stopped/.test(finalState.console)) {
    problems.push(`Codebude runtime console: ${finalState.console}`);
  }
  if (title.equals(titleWalk)) problems.push("Title virus walking animation did not advance");
  if (title.equals(build) || build.equals(wave)) problems.push("Smoke-test screenshots did not change");
  if (problems.length) {
    failed = true;
    console.log("PROBLEMS:\n" + problems.slice(0, 20).join("\n"));
  }
} catch (error) {
  failed = true;
  console.error(error?.stack ?? error);
} finally {
  await browser.close();
  server.close();
}
process.exit(failed ? 1 : 0);
