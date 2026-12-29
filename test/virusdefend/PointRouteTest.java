package virusdefend;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class PointRouteTest {
  @Test
  void sharedLayoutMatchesAuthoritativeTopLeftCoordinates() {
    assertEquals(640, Level.WIDTH);
    assertEquals(360, Level.HEIGHT);
    assertEquals(new Point(548, 168), Level.CPU_CENTER);
    assertEquals(64, Level.CPU_SPRITE_WIDTH);
    assertEquals(64, Level.CPU_SPRITE_HEIGHT);
    assertEquals(516, Level.CPU_LEFT_EDGE);

    assertEquals(List.of(
        new Point(-16, 82), new Point(112, 82), new Point(112, 122),
        new Point(384, 122), new Point(384, 152), new Point(512, 152)),
        Level.UPPER_WAYPOINTS);
    assertEquals(List.of(
        new Point(-16, 168), new Point(272, 168), new Point(272, 196),
        new Point(448, 196), new Point(448, 168), new Point(512, 168)),
        Level.MIDDLE_WAYPOINTS);
    assertEquals(List.of(
        new Point(-16, 272), new Point(112, 272), new Point(112, 230),
        new Point(384, 230), new Point(384, 184), new Point(512, 184)),
        Level.LOWER_WAYPOINTS);
    assertEquals(List.of(
        new Point(64, 116), new Point(176, 145), new Point(288, 145),
        new Point(432, 116), new Point(224, 199), new Point(336, 148),
        new Point(464, 224), new Point(512, 248), new Point(64, 238),
        new Point(128, 202), new Point(288, 252), new Point(400, 256)),
        Level.SOCKET_CENTERS);
    assertEquals(Level.UPPER_WAYPOINTS.get(0), Level.SPAWN_PORTS.get(0));
    assertEquals(Level.MIDDLE_WAYPOINTS.get(0), Level.SPAWN_PORTS.get(1));
    assertEquals(Level.LOWER_WAYPOINTS.get(0), Level.SPAWN_PORTS.get(2));
    assertEquals(Level.UPPER_ROUTE.end(), Level.UPPER_WAYPOINTS.get(5));
    assertEquals(Level.MIDDLE_ROUTE.end(), Level.MIDDLE_WAYPOINTS.get(5));
    assertEquals(Level.LOWER_ROUTE.end(), Level.LOWER_WAYPOINTS.get(5));

    // Scratch is centered x=-320..320, y=-180..180 with y up.
    Point topLeft = new Point(0, 0);
    assertEquals(-320, topLeft.x() - 320);
    assertEquals(180, 180 - topLeft.y());
    Point bottomRight = new Point(640, 360);
    assertEquals(320, bottomRight.x() - 320);
    assertEquals(-180, 180 - bottomRight.y());
  }

  @Test
  void cursorFollowsEveryWaypointAndClampsAtTheEndpoint() {
    Route route = new Route(new Point(0, 0), new Point(10, 0), new Point(10, 10));
    Route.Cursor cursor = route.cursor();
    assertEquals(new Point(0, 0), cursor.position());
    assertFalse(cursor.advance(5));
    assertEquals(new Point(5, 0), cursor.position());
    assertFalse(cursor.advance(5));
    assertEquals(new Point(10, 0), cursor.position());
    assertFalse(cursor.advance(5));
    assertEquals(new Point(10, 5), cursor.position());
    assertTrue(cursor.advance(100));
    assertEquals(new Point(10, 10), cursor.position());
    assertEquals(20, cursor.distance(), 1e-9);
    assertEquals(1, cursor.progress(), 1e-9);
    assertEquals(0, cursor.remaining(), 1e-9);
    assertTrue(cursor.isComplete());
  }

  @Test
  void samplingClampsAndIdentifiesSegments() {
    Route route = new Route(new Point(0, 0), new Point(10, 0), new Point(10, 10));
    assertEquals(new Point(0, 0), route.pointAt(-100));
    assertEquals(new Point(10, 10), route.pointAt(100));
    Route.Sample corner = route.sample(10);
    assertEquals(new Point(10, 0), corner.position());
    assertEquals(0, corner.segmentIndex());
    Route.Sample vertical = route.sample(15);
    assertEquals(1, vertical.segmentIndex());
    assertEquals(5, vertical.segmentOffset(), 1e-9);
    assertEquals(0.75, vertical.progress(), 1e-9);
    assertEquals(20, route.length(), 1e-9);
  }

  @Test
  void enemyMovementUsesWaypointsAndBaseSpeed() {
    Route route = new Route(new Point(0, 0), new Point(100, 0), new Point(100, 100));
    Enemy worm = new Enemy(1, EnemyType.WORM, route);
    worm.advance(1);
    assertEquals(58, worm.position().x(), 1e-9);
    assertEquals(0, worm.position().y(), 1e-9);
    assertEquals(58, worm.distanceTravelled(), 1e-9);
    worm.advance(1);
    assertEquals(100, worm.position().x(), 1e-9);
    assertEquals(16, worm.position().y(), 1e-9);
    assertEquals(116, worm.distanceTravelled(), 1e-9);
    assertFalse(worm.isAtCpu());
  }

  @Test
  void routeCollectionsAreImmutableAndDegenerateRoutesAreRejected() {
    Route route = new Route(new Point(0, 0), new Point(1, 0));
    assertThrows(UnsupportedOperationException.class,
        () -> route.waypoints().add(new Point(2, 0)));
    assertThrows(IllegalArgumentException.class,
        () -> new Route(new Point(0, 0), new Point(0, 0)));
    assertThrows(IllegalArgumentException.class,
        () -> new Route(List.of(new Point(0, 0))));
  }
}
