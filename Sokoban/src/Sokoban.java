import tester.*;
import javalib.impworld.*;
import javalib.worldimages.*;
import java.awt.*;
import java.util.function.*;
import java.util.*;

// constants interface to store all our constants
interface IConstants {
  double IMAGE_SCALING = 0.4;
  WorldImage WALL = new ScaleImage(new FromFileImage("wall.png"), IMAGE_SCALING);
  WorldImage BOX = new ScaleImage(new FromFileImage("box.png"), IMAGE_SCALING);
  WorldImage PLAYER_RIGHT = new ScaleImage(new FromFileImage("player.png"), IMAGE_SCALING);
  WorldImage PLAYER_LEFT = new ScaleImageXY(new FromFileImage("player.png"), -IMAGE_SCALING,
      IMAGE_SCALING);
  WorldImage PLAYER_UP = new RotateImage(PLAYER_RIGHT, -90);
  WorldImage PLAYER_DOWN = new RotateImage(PLAYER_RIGHT, 90);
  WorldImage RED_TROPHY = new ScaleImage(new FromFileImage("trophyRed.png"), IMAGE_SCALING);
  WorldImage GREEN_TROPHY = new ScaleImage(new FromFileImage("trophyGreen.png"), IMAGE_SCALING);
  WorldImage BLUE_TROPHY = new ScaleImage(new FromFileImage("trophyBlue.png"), IMAGE_SCALING);
  WorldImage YELLOW_TROPHY = new ScaleImage(new FromFileImage("trophyYellow.png"), IMAGE_SCALING);
  WorldImage HOLE = new ScaleImage(new FromFileImage("hole.png"), IMAGE_SCALING);
  WorldImage ICE = new ScaleImage(new FromFileImage("ice.png"), IMAGE_SCALING);
  int TILE_WIDTH = (int) WALL.getWidth();
}

// Utility class for functions
class Utils implements IConstants {
  // Converts a string into a grid of items
  ArrayList<ArrayList<IItem>> makeLevel(String level, ArrayList<Conversion> conversions) {
    ArrayList<String> rows = new Utils().splitString(level, "\n");

    ArrayList<ArrayList<IItem>> grid = new ArrayList<>();
    Convert converter = new Convert(conversions);
    // Converts each row and adds the result to the grid
    for (String row : rows) {
      grid.add(converter.apply(row));
    }
    return grid;
  }

  // Splits the given string into smaller strings at the given String and returns
  // the strings as a list, leaving out empty strings (where the divider appears
  // twice in a row)
  ArrayList<String> splitString(String s, String divider) {
    ArrayList<String> result = new ArrayList<>();
    String remaining = s;

    while (!remaining.equals("")) {
      int divIndex = remaining.indexOf(divider);

      if (divIndex == -1) {
        result.add(remaining);
        remaining = "";
      }
      else if (divIndex == 0) {
        remaining = remaining.substring(divIndex + divider.length());
      }
      else {
        result.add(remaining.substring(0, divIndex));
        remaining = remaining.substring(divIndex + divider.length());
      }
    }

    return result;
  }

  // verifies that a string is size 1, and throws an error if it is not
  String verifySingle(String s) {
    if (s.length() == 1) {
      return s;
    }
    else {
      throw new IllegalArgumentException("Must be a string of length 1");
    }
  }

  // gets the Posn adjacent to the given Posn in the given direction
  Posn adjacentPosn(Posn pos, Direction dir) {
    if (dir == Direction.UP) {
      return new Posn(pos.x, pos.y - 1);
    }
    else if (dir == Direction.DOWN) {
      return new Posn(pos.x, pos.y + 1);
    }
    else if (dir == Direction.LEFT) {
      return new Posn(pos.x - 1, pos.y);
    }
    else {
      return new Posn(pos.x + 1, pos.y);
    }
  }

  // Returns a grid with the same objects in the same positions but using
  // different list objects
  <T> ArrayList<ArrayList<T>> copyGrid(ArrayList<ArrayList<T>> grid) {
    ArrayList<ArrayList<T>> result = new ArrayList<>();
    for (ArrayList<T> row : grid) {
      ArrayList<T> newRow = new ArrayList<T>();
      for (T item : row) {
        newRow.add(item);
      }
      result.add(newRow);
    }
    return result;
  }
}

// all valid directions
enum Direction {
  UP, DOWN, LEFT, RIGHT;
}

// represents a game of Sokoban
class Game extends World {
  Level level;
  int score;

  Game(Level level) {
    this.level = level;
    this.score = 0;
  }

  /*- TEMPLATE
   * Fields:
   * ... this.level ...               -- Level
   * ... this.score ...               -- int
   * Methods:
   * ... this.makeScene() ...           -- WorldScene
   * ... this.onKeyEvent(String key) ...  -- World
   * ... this.lastScene(String msg) ...      -- WorldScene
   * Methods on Fields:
   * ... this.level.draw() ...                  -- WorldImage
   * ... this.level.levelWon() ...              -- boolean
   * ... this.level.levelLost() ...             -- boolean
   * ... this.level.findPlayer() ...            -- Posn
   * ... this.level.inBounds(Posn pos) ...      -- boolean
   * ... this.level.movePlayer(Direction dir) ...         -- void
   * ... this.level.moveAt(Posn pos, Direction dir) ...   -- void
   * ... this.level.replaceContent(Posn pos, IItem itm) ...   -- void
   * ... this.level.replaceGround(Posn pos, IItem itm) ...    -- void
   */

  // draws the level in this game
  public WorldScene makeScene() {
    WorldImage levelImg = this.level.draw();
    WorldImage scoreImg = new TextImage("< Score: " + this.score + " >", Color.BLACK);
    scoreImg = new OverlayImage(scoreImg, new RectangleImage((int) scoreImg.getWidth() + 4,
        (int) scoreImg.getHeight() + 10, OutlineMode.SOLID, Color.WHITE));

    levelImg = new OverlayOffsetAlign(AlignModeX.LEFT, AlignModeY.TOP, scoreImg, 0, 0, levelImg);
    int width = (int) levelImg.getWidth();
    int height = (int) levelImg.getHeight();

    WorldScene canvas = new WorldScene(width, height);
    canvas.placeImageXY(levelImg, (width / 2), (height / 2));
    return canvas;
  }

  // on key handler for this game based on what key you pressed
  public void onKeyEvent(String key) {
    if (key.equals("up")) {
      this.score += 1;
      this.level.activateMove(Direction.UP);
    }
    else if (key.equals("down")) {
      this.score += 1;
      this.level.activateMove(Direction.DOWN);
    }
    else if (key.equals("left")) {
      this.score += 1;
      this.level.activateMove(Direction.LEFT);
    }
    else if (key.equals("right")) {
      this.score += 1;
      this.level.activateMove(Direction.RIGHT);
    }
    else if (key.equals("u")) {
      if (this.level.getPrevState().isPresent()) {
        this.score += 1;
        this.level = this.level.getPrevState().get();
      }
    }

    if (this.level.levelWon()) {
      this.endOfWorld("win: score " + this.score);
    }
  }

  // ends the world if the level is ever lost
  public boolean shouldWorldEnd() {
    return this.level.levelLost();
  }

  // prints out the last scene of this world
  public WorldScene lastScene(String msg) {
    WorldScene canvas = this.makeScene();
    if (msg.startsWith("win")) {
      int score = Integer.valueOf(msg.substring(11));
      canvas.placeImageXY(
          new OverlayImage(new AboveImage(new TextImage("You Won!", Color.BLACK),
              new ComputedPixelImage(10, 10), new TextImage("Score: " + score, Color.BLACK)),
              new RectangleImage(100, 60, OutlineMode.SOLID, Color.YELLOW)),
          (canvas.width) / 2, (canvas.height) / 2);
    }
    return canvas;
  }
}

// Represents the contents of a level
class Level {
  ArrayList<ArrayList<IItem>> ground;
  ArrayList<ArrayList<IItem>> contents;
  // where the inner lists represent rows of items and the top left is (0, 0),
  // so a coordinate is ground.get(row).get(col) or ground.get(y).get(x)
  Optional<Level> prevState;

  Level(ArrayList<ArrayList<IItem>> ground, ArrayList<ArrayList<IItem>> contents) {
    this.ground = ground;
    this.contents = contents;
    
    this.prevState = Optional.empty();
  }

  Level(String ground, String contents) {
    ArrayList<Conversion> groundConversions = new ArrayList<>(Arrays.asList(
        new Conversion("_", new Blank()), new Conversion("O", new Hole()),
        new Conversion("I", new Ice()), new Conversion("R", new Target(Color.RED)),
        new Conversion("B", new Target(Color.BLUE)), new Conversion("G", new Target(Color.GREEN)),
        new Conversion("Y", new Target(Color.YELLOW))));
    ArrayList<Conversion> contentConversions = new ArrayList<>(Arrays.asList(
        new Conversion("_", new Blank()), new Conversion("B", new Box()),
        new Conversion("W", new Wall()), new Conversion("r", new Trophy(Color.RED)),
        new Conversion("b", new Trophy(Color.BLUE)), new Conversion("g", new Trophy(Color.GREEN)),
        new Conversion("y", new Trophy(Color.YELLOW)),
        new Conversion("^", new Player(Direction.UP)),
        new Conversion("v", new Player(Direction.DOWN)),
        new Conversion("<", new Player(Direction.LEFT)),
        new Conversion(">", new Player(Direction.RIGHT))));
    this.ground = new Utils().makeLevel(ground, groundConversions);
    this.contents = new Utils().makeLevel(contents, contentConversions);
    
    this.prevState = Optional.empty();
  }

  Level(ArrayList<ArrayList<IItem>> ground, ArrayList<ArrayList<IItem>> contents,
      Optional<Level> prevState) {
    this.ground = ground;
    this.contents = contents;
    this.prevState = prevState;
  }

  /*- TEMPLATE
  * Fields:
  * ... this.ground ...             -- ArrayList<ArrayList<IItem>>
  * ... this.contents ...           -- ArrayList<ArrayList<IItem>>
  * ... this.prevState ...          -- Optional<Level>
  * Methods:
  * ... this.draw() ...                   -- WorldImage
  * ... this.levelWon() ...               -- boolean
  * ... this.levelLost() ...              -- boolean
  * ... this.findPlayer() ...             -- Optional<Posn>
  * ... this.inBounds(Posn pos) ...       -- boolean
  * ... this.activateMove(Direction dir) ...        -- void
  * ... this.movePlayer(Direction dir) ...          -- void
  * ... this.moveAt(Posn pos, Direction dir) ...    -- void
  * ... this.clear(Posn pos) ...                    -- void
  * ... this.moveAgain(Posn pos, Direction dir) ...     -- void
  * ... this.replaceContent(Posn pos, IItem itm) ...    -- void
  * ... this.replaceGround(Posn pos, IItem itm) ...     -- void
  * ... this.updatePrevState() ...        -- void
  * ... this.getPrevState() ...           -- Optional<Level>
  * Methods on fields:
  * ArrayList methods on ground and contents
  * Optional methods on prevState
  */

  // draws this level
  WorldImage draw() {
    WorldImage fullImage = new EmptyImage();
    // builds an image for a row and adds it to the full image
    for (int row = 0; row < this.ground.size(); row += 1) {
      WorldImage rowImage = new EmptyImage();
      // builds an image for a cell and adds it to the image for the row
      for (int col = 0; col < this.ground.get(0).size(); col += 1) {
        WorldImage cellImage = new OverlayImage(this.contents.get(row).get(col).draw(),
            this.ground.get(row).get(col).draw());
        rowImage = new BesideImage(rowImage, cellImage);
      }
      fullImage = new AboveImage(fullImage, rowImage);
    }

    return fullImage;
  }

  // determines if this level is won
  boolean levelWon() {
    // checks every cell and if there is any target without a corresponding trophy,
    // returns false
    for (int row = 0; row < this.ground.size(); row += 1) {
      for (int col = 0; col < this.ground.get(0).size(); col += 1) {
        IItem groundItem = this.ground.get(row).get(col);
        IItem contentItem = this.contents.get(row).get(col);
        if (!groundItem.itemWon(contentItem)) {
          return false;
        }
      }
    }

    return true;
  }

  // determines if this level is lost
  boolean levelLost() {
    return this.findPlayer().isEmpty();
  }

  // finds the position of the player in this level
  Optional<Posn> findPlayer() {
    // goes through each row and checks for the player, returning its position if
    // found
    for (int y = 0; y < this.contents.size(); y += 1) {
      ArrayList<IItem> row = this.contents.get(y);
      // goes through each item in a row and checks for the player, returning its
      // position if found
      for (int x = 0; x < row.size(); x += 1) {
        if (row.get(x).sameItem(new Player(Direction.UP))) {
          return Optional.of(new Posn(x, y));
        }
      }
    }

    return Optional.empty();
  }

  // EFFECT: initiates a movement of the player in this level in the given
  // direction
  void activateMove(Direction dir) {
    this.updatePrevState();
    this.movePlayer(dir);
  }

  // EFFECT: moves the player in this level in the given direction (has no effect
  // if not possible)
  // Assumes the player exists
  void movePlayer(Direction dir) {
    Posn playerPosn = this.findPlayer().get();
    Posn targetPosn = new Utils().adjacentPosn(playerPosn, dir);

    this.replaceContent(playerPosn, new Player(dir));

    if (!this.inBounds(targetPosn)) {
      return;
    }

    IItem itemAtTarget = this.contents.get(targetPosn.y).get(targetPosn.x);
    if (itemAtTarget.isOpen()) {
      this.moveAt(playerPosn, dir);
    }
    else {
      Posn behindPosn = new Utils().adjacentPosn(targetPosn, dir);
      if (this.inBounds(behindPosn)) {
        IItem behindItem = this.contents.get(behindPosn.y).get(behindPosn.x);
        if (itemAtTarget.isMovable(behindItem)) {
          this.moveAt(targetPosn, dir);
          this.moveAt(playerPosn, dir);
        }
      }
    }
  }

  // EFFECT: moves the content item at the given position one space in the given
  // direction
  void moveAt(Posn pos, Direction dir) {
    IItem itemToMove = this.contents.get(pos.y).get(pos.x);
    Posn targetPosn = new Utils().adjacentPosn(pos, dir);
    if (!this.inBounds(targetPosn) || !this.contents.get(targetPosn.y).get(targetPosn.x).isOpen()) {
      return;
    }

    this.replaceContent(targetPosn, itemToMove);
    this.replaceContent(pos, new Blank());
    
    IItem groundAtTarget = this.ground.get(targetPosn.y).get(targetPosn.x);
    groundAtTarget.handleGround(this, targetPosn, dir);
  }
  
  // EFFECT: clears the given location, replacing whatever is there with blanks
  // both in ground and in contents
  void clear(Posn pos) {
    this.replaceContent(pos, new Blank());
    this.replaceGround(pos, new Blank());
  }
  
  // EFFECT: responds to ice to move the item at the given position another time
  void moveAgain(Posn pos, Direction dir) {
    if (pos.equals(this.findPlayer().get())) {
      this.movePlayer(dir);
    }
    else {
      this.moveAt(pos, dir);
    }
  }

  // EFFECT: replaces the content item in this level at the given position with
  // the given item,
  // assuming the position is in bounds
  void replaceContent(Posn pos, IItem itm) {
    if (this.inBounds(pos)) {
      this.contents.get(pos.y).set(pos.x, itm);
    }
  }

  // EFFECT: replaces the ground item in this level at the given position with the
  // given item,
  // assuming the position is in bounds
  void replaceGround(Posn pos, IItem itm) {
    if (this.inBounds(pos)) {
      this.ground.get(pos.y).set(pos.x, itm);
    }
  }

  // determines if a location is within the bounds of this level
  boolean inBounds(Posn pos) {
    return (pos.x >= 0) && (pos.x < this.ground.get(0).size()) && (pos.y >= 0)
        && (pos.y < this.ground.size());
  }

  // EFFECT: changes the prevState field to the current state of this level in
  // preparation for a move
  void updatePrevState() {
    this.prevState = Optional.of(new Level(new Utils().copyGrid(this.ground),
        new Utils().copyGrid(this.contents), this.prevState));
  }

  // returns the previous state of this level
  Optional<Level> getPrevState() {
    return this.prevState;
  }
}

// Represents an item that is in a level
interface IItem {
  // draws this item
  WorldImage draw();

  // determines if a target has its associated trophy on it and returns true for
  // other items
  boolean itemWon(IItem content);

  // determines if this item is a trophy of the given color
  boolean rightTrophy(Color color);

  // determines if two items are the same
  boolean sameItem(IItem itm);

  // determines if this is the same Blank
  boolean sameBlank(Blank itm);

  // determines if this is the same wall
  boolean sameWall(Wall itm);

  // determines if this is the same box
  boolean sameBox(Box itm);

  // determines if this is the same player
  boolean samePlayer(Player itm);

  // determines if this is the same trophy
  boolean sameTrophy(Trophy itm);

  // determines if this is the same target
  boolean sameTarget(Target itm);

  // determines if this is the same hole
  boolean sameHole(Hole itm);

  // determines if this is the same ice
  boolean sameIce(Ice itm);

  // determines if this is an open cell
  boolean isOpen();

  // determines if this object is movable and the given item can be moved into
  boolean isMovable(IItem atTarget);
  
  // for ground items with special rules, activates their rule in the given level
  // at the given position with movement in the given direction
  void handleGround(Level level, Posn pos, Direction dir);
}

// an abstract class for an item
abstract class AItem implements IItem, IConstants {
  /*- TEMPLATE
  * Fields:
  * None
  * Methods:
  * ... this.draw() ...       -- WorldImage
  * ... this.itemWon(IITem content) ...    -- Boolean
  * ... this.rightTrophy(Color color) ...  -- Boolean
  * ... this.sameItem(IItem itm) ...       -- Boolean
  * ... this.sameBlank(Blank itm) ...      -- Boolean
  * ... this.sameBox(Box itm) ...          -- Boolean
  * ... this.samePlayer(Player itm) ...    -- Boolean
  * ... this.sameTrophy(Trophy itm) ...    -- Boolean
  * ... this.sameTarget(Target itm) ...    -- Boolean
  * ... this.sameHole(Hole itm) ...        -- Boolean
  * ... this.sameIce(Ice itm) ...          -- Boolean
  * ... this.isOpen() ...                  -- Boolean
  * ... this.isMovable(IItem itm) ...      -- Boolean
  * ... this.handleGround(Level level, Posn pos) ...    -- void
  * Methods on fields:
  * No fields
  */

  // determines if an item is in a winning position
  public boolean itemWon(IItem content) {
    return true;
  }

  // determines if this item is a trophy of the given color
  public boolean rightTrophy(Color color) {
    return false;
  }

  // determines if this is the same Blank
  public boolean sameBlank(Blank itm) {
    return false;
  }

  // determines if this is the same wall
  public boolean sameWall(Wall itm) {
    return false;
  }

  // determines if this is the same box
  public boolean sameBox(Box itm) {
    return false;
  }

  // determines if this is the same player
  public boolean samePlayer(Player itm) {
    return false;
  }

  // determines if this is the same trophy
  public boolean sameTrophy(Trophy itm) {
    return false;
  }

  // determines if this is the same target
  public boolean sameTarget(Target itm) {
    return false;
  }

  // determines if this is the same target
  public boolean sameHole(Hole itm) {
    return false;
  }

  // determines if this is the same ice
  public boolean sameIce(Ice itm) {
    return false;
  }

  // determines if this is an open cell
  public boolean isOpen() {
    return false;
  }

  // determines if this object is movable and the given item can be moved into
  public boolean isMovable(IItem atTarget) {
    return false;
  }
  
  // for ground items with special rules, activates their rule in the given level
  // at the given position with movement in the given direction
  public void handleGround(Level level, Posn pos, Direction dir) {
    return;
  }
}

// represents a blank space
class Blank extends AItem {
  /*- TEMPLATE
   * Fields:
   * None
   * Methods:
   * ... this.draw() ...       -- WorldImage
   * ... this.itemWon(IITem content) ...    -- Boolean
   * ... this.rightTrophy(Color color) ...  -- Boolean
   * ... this.sameItem(IItem itm) ...       -- Boolean
   * ... this.sameBlank(Blank itm) ...      -- Boolean
   * ... this.sameBox(Box itm) ...          -- Boolean
   * ... this.samePlayer(Player itm) ...    -- Boolean
   * ... this.sameTrophy(Trophy itm) ...    -- Boolean
   * ... this.sameTarget(Target itm) ...    -- Boolean
   * ... this.sameHole(Hole itm) ...        -- Boolean
   * ... this.sameIce(Ice itm) ...          -- Boolean
   * ... this.isOpen() ...                  -- Boolean
   * ... this.isMovable(IItem itm) ...      -- Boolean 
   * ... this.handleGround(Level level, Posn pos) ...    -- void
   * Methods on fields:
   * No fields
   */

  // draws this blank
  public WorldImage draw() {
    return new ComputedPixelImage(TILE_WIDTH, TILE_WIDTH);
  }

  // determines if this blank is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.sameBlank(this);
  }

  // determines if this blank is the same as that blank
  public boolean sameBlank(Blank itm) {
    return true;
  }

  // determines if this is an open cell
  public boolean isOpen() {
    return true;
  }

  // determines if this object is movable and the given item can be moved into
  public boolean isMovable(IItem atTarget) {
    return atTarget.isOpen();
  }
}

// represents a wall
class Wall extends AItem {
  /*- TEMPLATE
   * Fields:
   * None
   * Methods:
   * ... this.draw() ...       -- WorldImage
   * ... this.itemWon(IITem content) ...    -- Boolean
   * ... this.rightTrophy(Color color) ...  -- Boolean
   * ... this.sameItem(IItem itm) ...       -- Boolean
   * ... this.sameBlank(Blank itm) ...      -- Boolean
   * ... this.sameBox(Box itm) ...          -- Boolean
   * ... this.samePlayer(Player itm) ...    -- Boolean
   * ... this.sameTrophy(Trophy itm) ...    -- Boolean
   * ... this.sameTarget(Target itm) ...    -- Boolean
   * ... this.sameHole(Hole itm) ...        -- Boolean
   * ... this.sameIce(Ice itm) ...          -- Boolean
   * ... this.isOpen() ...                  -- Boolean
   * ... this.isMovable(IItem itm) ...      -- Boolean
   * ... this.handleGround(Level level, Posn pos) ...    -- void
   * Methods on fields:
   * No fields
   */

  // draws this wall
  public WorldImage draw() {
    return WALL;
  }

  // determines if this wall is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.sameWall(this);
  }

  // determines if this wall is the same as that wall
  public boolean sameWall(Wall itm) {
    return true;
  }
}

// represents a pushable box
class Box extends AItem {
  /*- TEMPLATE
   * Fields:
   * None
   * Methods:
   * ... this.draw() ...       -- WorldImage
   * ... this.itemWon(IITem content) ...    -- Boolean
   * ... this.rightTrophy(Color color) ...  -- Boolean
   * ... this.sameItem(IItem itm) ...       -- Boolean
   * ... this.sameBlank(Blank itm) ...      -- Boolean
   * ... this.sameBox(Box itm) ...          -- Boolean
   * ... this.samePlayer(Player itm) ...    -- Boolean
   * ... this.sameTrophy(Trophy itm) ...    -- Boolean
   * ... this.sameTarget(Target itm) ...    -- Boolean
   * ... this.sameHole(Hole itm) ...        -- Boolean
   * ... this.sameIce(Ice itm) ...          -- Boolean
   * ... this.isOpen() ...                  -- Boolean
   * ... this.isMovable(IItem itm) ...      -- Boolean
   * ... this.handleGround(Level level, Posn pos) ...    -- void
   * Methods on fields:
   * No fields
   */

  // draws this box
  public WorldImage draw() {
    return BOX;
  }

  // determines if this box is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.sameBox(this);
  }

  // determines if this box is the same as that box
  public boolean sameBox(Box itm) {
    return true;
  }

  // determines if this object is movable and the given item can be moved into
  public boolean isMovable(IItem atTarget) {
    return atTarget.isOpen();
  }
}

// represents the player
class Player extends AItem {
  Direction dir;

  Player(Direction dir) {
    this.dir = dir;
  }

  /*- TEMPLATE
   * Fields:
   * ... this.dir ...   -- Direction
   * Methods:
   * ... this.draw() ...       -- WorldImage
   * ... this.itemWon(IITem content) ...    -- Boolean
   * ... this.rightTrophy(Color color) ...  -- Boolean
   * ... this.sameItem(IItem itm) ...       -- Boolean
   * ... this.sameBlank(Blank itm) ...      -- Boolean
   * ... this.sameBox(Box itm) ...          -- Boolean
   * ... this.samePlayer(Player itm) ...    -- Boolean
   * ... this.sameTrophy(Trophy itm) ...    -- Boolean
   * ... this.sameTarget(Target itm) ...    -- Boolean
   * ... this.sameHole(Hole itm) ...        -- Boolean
   * ... this.sameIce(Ice itm) ...          -- Boolean
   * ... this.isOpen() ...                  -- Boolean
   * ... this.isMovable(IItem itm) ...      -- Boolean
   * ... this.handleGround(Level level, Posn pos) ...    -- void
   * Methods on fields:
   * None
   */

  // draws this player
  public WorldImage draw() {
    if (this.dir == Direction.LEFT) {
      return PLAYER_LEFT;
    }
    else if (this.dir == Direction.RIGHT) {
      return PLAYER_RIGHT;
    }
    else if (this.dir == Direction.UP) {
      return PLAYER_UP;
    }
    else {
      return PLAYER_DOWN;
    }
  }

  // determines if this player is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.samePlayer(this);
  }

  // determines if this player is the same as that player
  // it is the same player regardless of direction
  public boolean samePlayer(Player itm) {
    return true;
  }
}

// represents a colored trophy
class Trophy extends AItem {
  Color color;

  Trophy(Color color) {
    if (color == Color.RED || color == Color.BLUE || color == Color.GREEN
        || color == Color.YELLOW) {
      this.color = color;
    }
    else {
      throw new IllegalArgumentException("this is not a valid color");
    }
  }

  /*- TEMPLATE
   * Fields:
   * ... this.color ...   -- Color
   * Methods:
   * ... this.draw() ...       -- WorldImage
   * ... this.itemWon(IITem content) ...    -- Boolean
   * ... this.rightTrophy(Color color) ...  -- Boolean
   * ... this.sameItem(IItem itm) ...       -- Boolean
   * ... this.sameBlank(Blank itm) ...      -- Boolean
   * ... this.sameBox(Box itm) ...          -- Boolean
   * ... this.samePlayer(Player itm) ...    -- Boolean
   * ... this.sameTrophy(Trophy itm) ...    -- Boolean
   * ... this.sameTarget(Target itm) ...    -- Boolean
   * ... this.sameHole(Hole itm) ...        -- Boolean
   * ... this.sameIce(Ice itm) ...          -- Boolean
   * ... this.isOpen() ...                  -- Boolean
   * ... this.isMovable(IItem itm) ...      -- Boolean
   * ... this.handleGround(Level level, Posn pos) ...    -- void
   * Methods on fields:
   * None
   */

  // draws this trophy
  public WorldImage draw() {
    if (this.color.equals(Color.RED)) {
      return RED_TROPHY;
    }
    else if (this.color.equals(Color.GREEN)) {
      return GREEN_TROPHY;
    }
    else if (this.color.equals(Color.BLUE)) {
      return BLUE_TROPHY;
    }
    else {
      return YELLOW_TROPHY;
    }
  }

  // determines if this trophy is the given color
  public boolean rightTrophy(Color color) {
    return this.color.equals(color);
  }

  // determines if this trophy is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.sameTrophy(this);
  }

  // determines if this trophy is the same as that trophy
  public boolean sameTrophy(Trophy itm) {
    return this.color.equals(itm.color);
  }

  // determines if this object is movable and the given item can be moved into
  public boolean isMovable(IItem atTarget) {
    return atTarget.isOpen();
  }
}

// represents a colored target
class Target extends AItem {
  Color color;

  Target(Color color) {
    if (color == Color.RED || color == Color.BLUE || color == Color.GREEN
        || color == Color.YELLOW) {
      this.color = color;
    }
    else {
      throw new IllegalArgumentException("this is not a valid color");
    }
  }

  /*- TEMPLATE
   * Fields:
   * ... this.color ...   -- Color
   * Methods:
   * ... this.draw() ...       -- WorldImage
   * ... this.itemWon(IITem content) ...    -- Boolean
   * ... this.rightTrophy(Color color) ...  -- Boolean
   * ... this.sameItem(IItem itm) ...       -- Boolean
   * ... this.sameBlank(Blank itm) ...      -- Boolean
   * ... this.sameBox(Box itm) ...          -- Boolean
   * ... this.samePlayer(Player itm) ...    -- Boolean
   * ... this.sameTrophy(Trophy itm) ...    -- Boolean
   * ... this.sameTarget(Target itm) ...    -- Boolean
   * ... this.sameHole(Hole itm) ...        -- Boolean
   * ... this.sameIce(Ice itm) ...          -- Boolean
   * ... this.isOpen() ...                  -- Boolean
   * ... this.isMovable(IItem itm) ...      -- Boolean
   * ... this.handleGround(Level level, Posn pos) ...    -- void
   * Methods on fields:
   * None
   */

  // draws this target
  public WorldImage draw() {
    WorldImage base = new CircleImage(3 * TILE_WIDTH / 8, OutlineMode.SOLID, this.color);
    WorldImage level2 = new OverlayImage(
        new CircleImage(2 * TILE_WIDTH / 8, OutlineMode.SOLID, Color.WHITE), base);
    WorldImage full = new OverlayImage(
        new CircleImage(1 * TILE_WIDTH / 8, OutlineMode.SOLID, this.color), level2);
    return new OverlayImage(full, new ComputedPixelImage(TILE_WIDTH, TILE_WIDTH));
  }

  // determines if this target is in a winning state, ie
  // whether it has the right color trophy on top of it
  public boolean itemWon(IItem content) {
    return content.rightTrophy(this.color);
  }

  // determines if target item is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.sameTarget(this);
  }

  // determines if this target is the same as that target
  public boolean sameTarget(Target itm) {
    return this.color.equals(itm.color);
  }
}

// represents a hole
class Hole extends AItem {
  /*- TEMPLATE
   * Fields:
   * None
   * Methods:
   * ... this.draw() ...       -- WorldImage
   * ... this.itemWon(IITem content) ...    -- Boolean
   * ... this.rightTrophy(Color color) ...  -- Boolean
   * ... this.sameItem(IItem itm) ...       -- Boolean
   * ... this.sameBlank(Blank itm) ...      -- Boolean
   * ... this.sameBox(Box itm) ...          -- Boolean
   * ... this.samePlayer(Player itm) ...    -- Boolean
   * ... this.sameTrophy(Trophy itm) ...    -- Boolean
   * ... this.sameTarget(Target itm) ...    -- Boolean
   * ... this.sameHole(Hole itm) ...        -- Boolean
   * ... this.sameIce(Ice itm) ...          -- Boolean
   * ... this.isOpen() ...                  -- Boolean
   * ... this.isMovable(IItem itm) ...      -- Boolean
   * ... this.handleGround(Level level, Posn pos) ...    -- void
   * Methods on fields:
   * No fields
   */

  // draws this hole
  public WorldImage draw() {
    return HOLE;
  }

  // determines if this hole is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.sameHole(this);
  }

  // determines if this hole is the same as that hole
  public boolean sameHole(Hole itm) {
    return true;
  }
  
  // activates the hole behavior in the given level at the given position
  public void handleGround(Level level, Posn pos, Direction dir) {
    level.clear(pos);
  }
}

// represents an ice tile
class Ice extends AItem {
  /*- TEMPLATE
  * Fields:
  * None
  * Methods:
  * ... this.draw() ...       -- WorldImage
  * ... this.itemWon(IITem content) ...    -- Boolean
  * ... this.rightTrophy(Color color) ...  -- Boolean
  * ... this.sameItem(IItem itm) ...       -- Boolean
  * ... this.sameBlank(Blank itm) ...      -- Boolean
  * ... this.sameBox(Box itm) ...          -- Boolean
  * ... this.samePlayer(Player itm) ...    -- Boolean
  * ... this.sameTrophy(Trophy itm) ...    -- Boolean
  * ... this.sameTarget(Target itm) ...    -- Boolean
  * ... this.sameHole(Hole itm) ...        -- Boolean
  * ... this.sameIce(Ice itm) ...          -- Boolean
  * ... this.isOpen() ...                  -- Boolean
  * ... this.isMovable(IItem itm) ...      -- Boolean
  * ... this.handleGround(Level level, Posn pos) ...    -- void
  * Methods on fields:
  * No fields
  */

  // draws this ice tile
  public WorldImage draw() {
    return ICE;
  }

  // determines if this ice is the same as that item
  public boolean sameItem(IItem itm) {
    return itm.sameIce(this);
  }

  // determines if this ice is the same as that ice
  public boolean sameIce(Ice itm) {
    return true;
  }
  
  // activates the ice behavior in the given level at the given position
  public void handleGround(Level level, Posn pos, Direction dir) {
    level.moveAgain(pos, dir);
  }
}

// Represents a conversion from a String to an IItem
// Throws an error if the string is not of length 1
class Conversion {
  String input;
  IItem output;

  Conversion(String input, IItem output) {
    this.input = new Utils().verifySingle(input);
    this.output = output;
  }

  /*- TEMPLATE
   * Fields:
   * ... this.input ...         -- String
   * ... this.output ...        -- IItem
   * Methods:
   * ... this.convertsFor(String s) ...    -- String
   * ... this.getOutput() ...   -- IItem
   * Methods on Fields:
   * None relevant
   */

  // Determines if this Conversion will convert the given String
  boolean convertsFor(String s) {
    return this.input.equals(s);
  }

  // Returns the IItem that this Conversion will convert a String to
  IItem getOutput() {
    return output;
  }
}

// A function to convert a string into items, given the conversions
class Convert implements Function<String, ArrayList<IItem>> {
  ArrayList<Conversion> conversions;

  Convert(ArrayList<Conversion> conversions) {
    this.conversions = conversions;
  }

  /*- TEMPLATE
   * Fields:
   * ... this.conversions ...              -- ArrayList<Conversion>
   * Methods:
   * ... this.apply(String s) ...          -- ArrayList<IItem>
   * Methods on Fields:
   * ArrayList methods on conversions
   */

  // applies a conversion
  public ArrayList<IItem> apply(String s) {
    ArrayList<IItem> result = new ArrayList<>();
    FindConversion finder = new FindConversion(conversions);

    // Converts each character in the string and adds the result to the list
    for (int i = 0; i < s.length(); i += 1) {
      result.add(finder.apply(s.substring(i, i + 1)));
    }

    return result;
  }
}

// A function to find the (first) conversion for a given String
// in a specified list of conversions
class FindConversion implements Function<String, IItem> {
  ArrayList<Conversion> conversions;

  FindConversion(ArrayList<Conversion> conversions) {
    this.conversions = conversions;
  }

  /*- TEMPLATE
   * Fields:
   * ... this.conversions ...        -- ArrayList<Conversions>
   * Methods:
   * ... this.apply(String c) ...   -- Boolean
   * Methods on fields:
   * ArrayList methods on conversions
   */

  // finds a value associated with a key; throws an error if no Conversion in the
  // list handles the key
  public IItem apply(String s) {
    // checks each conversion in the list and returns the output of the first one
    // that matches the key
    for (Conversion conversion : this.conversions) {
      if (conversion.convertsFor(s)) {
        return conversion.getOutput();
      }
    }

    throw new RuntimeException("Could not find a conversion for " + s);
  }
}

class ExampleGame implements IConstants {
  IItem blank = new Blank();
  IItem wall = new Wall();
  IItem box = new Box();
  IItem playerLeft = new Player(Direction.LEFT);
  IItem playerRight = new Player(Direction.RIGHT);
  IItem playerUp = new Player(Direction.UP);
  IItem playerDown = new Player(Direction.DOWN);
  IItem trophyR = new Trophy(Color.RED);
  IItem trophyG = new Trophy(Color.GREEN);
  IItem trophyB = new Trophy(Color.BLUE);
  IItem trophyY = new Trophy(Color.YELLOW);
  IItem targetR = new Target(Color.RED);
  IItem targetG = new Target(Color.GREEN);
  IItem targetB = new Target(Color.BLUE);
  IItem targetY = new Target(Color.YELLOW);
  IItem hole = new Hole();
  IItem ice = new Ice();

  // Tests the draw method for IItems
  boolean testItemDraw(Tester t) {
    return t.checkExpect(blank.draw(), new ComputedPixelImage(TILE_WIDTH, TILE_WIDTH))
        && t.checkExpect(box
            .draw(), BOX)
        && t.checkExpect(targetY.draw(), new OverlayImage(
            new OverlayImage(new CircleImage(1 * TILE_WIDTH / 8, OutlineMode.SOLID, Color.YELLOW),
                new OverlayImage(
                    new CircleImage(2 * TILE_WIDTH / 8, OutlineMode.SOLID, Color.WHITE),
                    new CircleImage(3 * TILE_WIDTH / 8, OutlineMode.SOLID, Color.YELLOW))),
            new ComputedPixelImage(TILE_WIDTH, TILE_WIDTH)))
        && t.checkExpect(playerRight.draw(), PLAYER_RIGHT);
  }

  // Tests the various sameX methods for IItems
  boolean testItemSame(Tester t) {
    return t.checkExpect(blank.sameBlank(new Blank()), true)
        && t.checkExpect(playerUp.sameBlank(new Blank()), false)
        && t.checkExpect(wall.sameWall(new Wall()), true)
        && t.checkExpect(targetB.sameWall(new Wall()), false)
        && t.checkExpect(box.sameBox(new Box()), true)
        && t.checkExpect(wall.sameBox(new Box()), false)
        && t.checkExpect(playerDown.samePlayer(new Player(Direction.UP)), true)
        && t.checkExpect(trophyG.samePlayer(new Player(Direction.UP)), false)
        && t.checkExpect(trophyR.sameTrophy(new Trophy(Color.RED)), true)
        && t.checkExpect(trophyY.sameTrophy(new Trophy(Color.RED)), false)
        && t.checkExpect(box.sameTrophy(new Trophy(Color.RED)), false)
        && t.checkExpect(targetG.sameTarget(new Target(Color.GREEN)), true)
        && t.checkExpect(targetB.sameTarget(new Target(Color.GREEN)), false)
        && t.checkExpect(blank.sameTarget(new Target(Color.GREEN)), false)
        && t.checkExpect(hole.sameHole(new Hole()), true)
        && t.checkExpect(wall.sameHole(new Hole()), false) && t.checkExpect(box.sameItem(box), true)
        && t.checkExpect(ice.sameIce(new Ice()), true)
        && t.checkExpect(playerLeft.sameIce(new Ice()), false)
        && t.checkExpect(playerLeft.sameItem(playerRight), true)
        && t.checkExpect(trophyR.sameItem(playerUp), false)
        && t.checkExpect(targetB.sameItem(targetY), false);
  }

  // Tests the itemWon and rightTrophy methods for IItems
  boolean testItemVictory(Tester t) {
    return t.checkExpect(playerLeft.rightTrophy(Color.RED), false)
        && t.checkExpect(trophyB.rightTrophy(Color.RED), false)
        && t.checkExpect(trophyR.rightTrophy(Color.RED), true)

        && t.checkExpect(blank.itemWon(blank), true)
        && t.checkExpect(targetG.itemWon(trophyG), true)
        && t.checkExpect(targetY.itemWon(trophyG), false);
  }

  // Tests the isOpen and isMovable methods for IItems
  boolean testIsOpen(Tester t) {
    return t.checkExpect(blank.isOpen(), true) && t.checkExpect(box.isOpen(), false)
        && t.checkExpect(box.isMovable(blank), true)
        && t.checkExpect(trophyG.isMovable(blank), true)
        && t.checkExpect(wall.isMovable(blank), false)
        && t.checkExpect(trophyY.isMovable(box), false);
  }

  // Tests the Utils splitString and verifySingle functions
  boolean testUtilsString(Tester t) {
    Utils u = new Utils();
    return t.checkExpect(u.splitString("this is a string ", " "),
        new ArrayList<>(Arrays.asList("this", "is", "a", "string")))
        && t.checkExpect(u.splitString("\n\n__\nhello \n)as", "\n"),
            new ArrayList<>(Arrays.asList("__", "hello ", ")as")))
        && t.checkExpect(u.splitString("ahibhic", "hi"),
            new ArrayList<>(Arrays.asList("a", "b", "c")))

        && t.checkExpect(u.verifySingle("s"), "s")
        && t.checkException(new IllegalArgumentException("Must be a string of length 1"), u,
            "verifySingle", "")
        && t.checkException(new IllegalArgumentException("Must be a string of length 1"), u,
            "verifySingle", "hi");
  }

  // Tests the Utils adjacentPosn function
  boolean testUtilsAdjPosn(Tester t) {
    Utils u = new Utils();
    Posn pos = new Posn(2, 3);
    return t.checkExpect(u.adjacentPosn(pos, Direction.UP), new Posn(2, 2))
        && t.checkExpect(u.adjacentPosn(pos, Direction.DOWN), new Posn(2, 4))
        && t.checkExpect(u.adjacentPosn(pos, Direction.LEFT), new Posn(1, 3))
        && t.checkExpect(u.adjacentPosn(pos, Direction.RIGHT), new Posn(3, 3));
  }

  // Tests the Utils copyGrid function
  boolean testsCopyGrid(Tester t) {
    Utils u = new Utils();
    ArrayList<ArrayList<Integer>> grid = new ArrayList<>(Arrays.asList(
        new ArrayList<>(Arrays.asList(2, 3, 5)), new ArrayList<>(Arrays.asList(7, 11, 13))));
    ArrayList<ArrayList<Integer>> grid2 = grid;
    ArrayList<ArrayList<Integer>> gridCopy = u.copyGrid(grid);

    grid.get(0).set(0, 1);
    return t.checkExpect(grid2.get(0).get(0), 1) && t.checkExpect(gridCopy.get(0).get(0), 2);
  }

  // Tests constructing Conversions
  boolean testConvConstruct(Tester t) {
    return t.checkConstructorException(new IllegalArgumentException("Must be a string of length 1"),
        "Conversion", "hi", trophyR);
  }

  // Tests the convertsFor and getOutput methods for Conversions
  boolean testConvIO(Tester t) {
    Conversion blankConv = new Conversion("_", blank);
    return t.checkExpect(blankConv.convertsFor("_"), true)
        && t.checkExpect(blankConv.convertsFor("B"), false)
        && t.checkExpect(blankConv.getOutput(), blank);
  }

  // Tests the FindConversion, and Convert functions
  boolean testConverting(Tester t) {
    ArrayList<Conversion> conversions = new ArrayList<>(
        Arrays.asList(new Conversion("B", box), new Conversion("W", wall)));
    FindConversion finder = new FindConversion(conversions);
    Convert converter = new Convert(conversions);
    return t.checkExpect(finder.apply("B"), box)
        && t.checkException(new RuntimeException("Could not find a conversion for _"), finder,
            "apply", "_")
        && t.checkExpect(converter.apply("BBWBWW"),
            new ArrayList<>(
                Arrays.asList(new Box(), new Box(), new Wall(), new Box(), new Wall(), new Wall())))
        && t.checkException(new RuntimeException("Could not find a conversion for _"), converter,
            "apply", "WBW_BBW");
  }

  // Tests the string constructor for levels (and by extension, the Utils
  // makeLevel method)
  boolean testConstructor(Tester t) {
    ArrayList<IItem> row1g = new ArrayList<>(Arrays.asList(blank, blank, blank, blank, blank));
    ArrayList<IItem> row2g = new ArrayList<>(Arrays.asList(blank, blank, blank, hole, blank));
    ArrayList<IItem> row3g = new ArrayList<>(Arrays.asList(blank, blank, targetB, blank, blank));
    ArrayList<IItem> row4g = new ArrayList<>(Arrays.asList(blank, blank, blank, blank, blank));
    ArrayList<IItem> row5g = new ArrayList<>(Arrays.asList(blank, blank, blank, blank, blank));
    ArrayList<ArrayList<IItem>> manualGround = new ArrayList<>(
        Arrays.asList(row1g, row2g, row3g, row4g, row5g));
    ArrayList<IItem> row1c = new ArrayList<>(Arrays.asList(blank, blank, wall, blank, blank));
    ArrayList<IItem> row2c = new ArrayList<>(Arrays.asList(blank, wall, blank, wall, blank));
    ArrayList<IItem> row3c = new ArrayList<>(Arrays.asList(wall, blank, playerUp, blank, wall));
    ArrayList<IItem> row4c = new ArrayList<>(Arrays.asList(wall, trophyB, box, blank, wall));
    ArrayList<IItem> row5c = new ArrayList<>(Arrays.asList(wall, wall, wall, wall, wall));
    ArrayList<ArrayList<IItem>> manualContent = new ArrayList<>(
        Arrays.asList(row1c, row2c, row3c, row4c, row5c));
    Level manualConstruction = new Level(manualGround, manualContent);
    String stringGround = "_____\n___O_\n__B__\n_____\n_____";
    String stringContent = "__W__\n_W_W_\nW_^_W\nWbB_W\nWWWWW";
    return t.checkExpect(manualConstruction, new Level(stringGround, stringContent));
  }

  // Tests the draw method for Levels
  boolean testDrawLevel(Tester t) {
    Level lvl = new Level("B_\n_Y", "yB\n_b");
    WorldImage topLeft = new OverlayImage(new Trophy(Color.YELLOW).draw(),
        new Target(Color.BLUE).draw());
    WorldImage topRight = new OverlayImage(new Box().draw(), new Blank().draw());
    WorldImage bottomLeft = new OverlayImage(new Blank().draw(), new Blank().draw());
    WorldImage bottomRight = new OverlayImage(new Trophy(Color.BLUE).draw(),
        new Target(Color.YELLOW).draw());
    WorldImage topRow = new BesideImage(new BesideImage(new EmptyImage(), topLeft), topRight);
    WorldImage bottomRow = new BesideImage(new BesideImage(new EmptyImage(), bottomLeft),
        bottomRight);
    WorldImage score = new TextImage("| Score: 0 |", Color.BLACK);
    score = new OverlayImage(score, new RectangleImage((int) score.getWidth() + 6,
        (int) score.getHeight() + 4, OutlineMode.SOLID, Color.WHITE));

    return t.checkExpect(lvl.draw(),
        new AboveImage(new AboveImage(new EmptyImage(), topRow), bottomRow));
  }

  String wonLevelGround = "R_B\n_R_\n__Y";
  String wonLevelContents = "r_b\n^r_\n__y";
  String lostLevelGround = "__\n_G";
  String lostLevelContents = "B_\n__";
  String otherLevelGround = "__RR\nO___";
  String otherLevelContents = "rr__\n__B<";
  Level wonLevel = new Level(wonLevelGround, wonLevelContents);
  Level lostLevel = new Level(lostLevelGround, lostLevelContents);
  Level otherLevel = new Level(otherLevelGround, otherLevelContents);

  // Tests the levelWon and levelLost methods for Levels
  boolean testEndGame(Tester t) {
    return t.checkExpect(wonLevel.levelWon(), true) && t.checkExpect(wonLevel.levelLost(), false)
        && t.checkExpect(lostLevel.levelWon(), false) && t.checkExpect(lostLevel.levelLost(), true)
        && t.checkExpect(otherLevel.levelWon(), false)
        && t.checkExpect(otherLevel.levelLost(), false);
  }

  // Tests the findPlayer method for Levels
  boolean testFindPlayer(Tester t) {
    return t.checkExpect(otherLevel.findPlayer(), Optional.of(new Posn(3, 1)))
        && t.checkExpect(new Level("___", "WBr").findPlayer(), Optional.empty());
  }

  // Tests the inBounds method for Levels
  boolean testInbounds(Tester t) {
    return t.checkExpect(lostLevel.inBounds(new Posn(1, 1)), true)
        && t.checkExpect(wonLevel.inBounds(new Posn(3, 2)), false);
  }

  // Tests the replaceGround and replaceContent methods for Levels
  void testReplaceItem(Tester t) {
    Level lvl = new Level("__RR\nO___", "rr__\n__B<");
    lvl.replaceGround(new Posn(2, 1), new Hole());
    t.checkExpect(lvl.ground, new Level("__RR\nO_O_", "rr__\n__B<").ground);
    lvl.replaceGround(new Posn(5, 3), new Blank());
    t.checkExpect(lvl.ground, new Level("__RR\nO_O_", "rr__\n__B<").ground);
    lvl.replaceContent(new Posn(0, 0), new Trophy(Color.YELLOW));
    t.checkExpect(lvl.contents, new Level("__RR\nO_O_", "yr__\n__B<").contents);
    lvl.replaceContent(new Posn(-1, 0), new Trophy(Color.YELLOW));
    t.checkExpect(lvl.contents, new Level("__RR\nO_O_", "yr__\n__B<").contents);
  }
  
  // Tests the clear method for Levels
  void testClear(Tester t) {
    Level lvl = new Level("B", "b");
    lvl.clear(new Posn(0, 0));
    Level empty = new Level("_", "_");
    t.checkExpect(lvl.ground, empty.ground);
    t.checkExpect(lvl.contents, empty.contents);
  }

  // Tests the moveAt method for Levels
  void testMoveAt(Tester t) {
    String grounds = "_______\n" + "_______\n" + "__O____\n" + "_ORO___\n" + "__O____\n"
        + "_______\n" + "_______";
    String contents = "WWWWWWW\n" + "W_>___W\n" + "W___r_W\n" + "W___B_W\n" + "W_____W\n"
        + "W_____W\n" + "WWWWWWW";
    Level testLvl = new Level(grounds, contents);
    t.checkExpect(testLvl.contents.get(1).get(2), new Player(Direction.RIGHT));
    testLvl.moveAt(new Posn(2, 1), Direction.DOWN);
    t.checkExpect(testLvl.findPlayer(), Optional.empty());
    t.checkExpect(testLvl.ground.get(2).get(2), new Blank());

    Level testLvl2 = new Level(grounds, contents);
    t.checkExpect(testLvl2.contents.get(1).get(2), new Player(Direction.RIGHT));
    testLvl2.moveAt(new Posn(2, 1), Direction.RIGHT);
    t.checkExpect(testLvl2.findPlayer(), Optional.of(new Posn(3, 1)));
    t.checkExpect(testLvl2.ground.get(2).get(2), new Hole());
  }

  // Tests the movePlayer method for Levels
  void testMovePlayer(Tester t) {
    Level lvl = new Level("____\n____", "W>BB\n__B_");
    lvl.movePlayer(Direction.UP);
    t.checkExpect(lvl.contents, new Level("____\n____", "W^BB\n__B_").contents);
    lvl.movePlayer(Direction.LEFT);
    t.checkExpect(lvl.contents, new Level("____\n____", "W<BB\n__B_").contents);
    lvl.movePlayer(Direction.RIGHT);
    t.checkExpect(lvl.contents, new Level("____\n____", "W>BB\n__B_").contents);
    lvl.movePlayer(Direction.DOWN);
    t.checkExpect(lvl.contents, new Level("____\n____", "W_BB\n_vB_").contents);
    lvl.movePlayer(Direction.RIGHT);
    t.checkExpect(lvl.contents, new Level("____\n____", "W_BB\n__>B").contents);
  }

  // Tests the updatePrevState method for Levels
  void testUpdatePrevState(Tester t) {
    Level lvl = new Level("__", ">_");
    lvl.updatePrevState();
    t.checkExpect(lvl.prevState.get().contents, lvl.contents);
    lvl.movePlayer(Direction.RIGHT);
    Level lvl2 = new Level("__", ">_");
    t.checkExpect(lvl.prevState.get().ground, lvl2.ground);
    t.checkExpect(lvl.prevState.get().contents, lvl2.contents);
  }
  
  // Tests holes
  void testHole(Tester t) {
    Level lvl = new Level("__O", ">B_");
    lvl.movePlayer(Direction.RIGHT);
    Level lvl2 = new Level("___", "_>_");
    t.checkExpect(lvl.ground, lvl2.ground);
    t.checkExpect(lvl.contents, lvl2.contents);
  }
  
  // Tests ice
  void testIce(Tester t) {
    Level lvl = new Level("_IIII__", ">_r____");
    lvl.movePlayer(Direction.RIGHT);
    Level lvl2 = new Level("_IIII__", "_____>r");
    t.checkExpect(lvl.ground, lvl2.ground);
    t.checkExpect(lvl.contents, lvl2.contents);
  }

  String groundLevel1 = "________\n" + "________\n" + "_B______\n" + "_____G__\n" + "_R______\n"
      + "____Y___\n" + "___B__R_\n" + "____G___\n" + "________";
  String contentsLevel1 = "__WWWWW_\n" + "WWW___W_\n" + "W_>b__W_\n" + "WWW_g_W_\n" + "W_WWy_W_\n"
      + "W_W___WW\n" + "Wr_bgr_W\n" + "W______W\n" + "WWWWWWWW";
  Level level1 = new Level(groundLevel1, contentsLevel1);

  String groundHole = "_______\n" + "_______\n" + "__O____\n" + "_ORO___\n" + "__O____\n"
      + "_______\n" + "_______";
  String contentsHole = "WWWWWWW\n" + "W_>___W\n" + "W___r_W\n" + "W___B_W\n" + "W_____W\n"
      + "W_____W\n" + "WWWWWWW";
  Level levelHole = new Level(groundHole, contentsHole);

  String groundIce = "________\n__YI____\n__II____\n________\n________";
  String contentsIce = "_WWWWWWW\nWW_____W\nW>y____W\nWW___WWW\n_WWWWW__";
  Level levelIce = new Level(groundIce, contentsIce);

  // Runs Big Bang
  void testBigBang(Tester t) {
    Level l = level1;
    WorldImage levelImg = l.draw();
    new Game(l).bigBang((int) (levelImg.getWidth()), (int) (levelImg.getHeight()), 0.1);
  }

}
