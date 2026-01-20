import tester.*;
import javalib.impworld.*;
import javalib.worldimages.*;

import java.awt.Color;
import java.util.*;

// Represents a grid of pixels
class PixelGrid {
  HeadSentinel head;

  PixelGrid(HeadSentinel head) {
    this.head = head;
  }

  // Constructs a PixelGrid from a file name
  PixelGrid(String fileName) {
    FromFileImage img = new FromFileImage(fileName);
    int width = (int) img.getWidth();
    int height = (int) img.getHeight();

    this.head = new HeadSentinel();

    // Outer loop makes RowSentinels and attaches them to the head
    // Inner loop makes Pixels and attaches them to their row
    for (int y = 0; y < height; y += 1) {
      RowSentinel rowHead = new RowSentinel();
      this.head.addAtBottom(rowHead);

      for (int x = 0; x < width; x += 1) {
        Pixel p = new Pixel(img.getColorAt(x, y));
        rowHead.addAtRight(p);
      }
    }

    // Connects the columns
    for (int x = 1; x <= width; x += 1) {
      ColSentinel colHead = new ColSentinel();
      this.head.addAtRight(colHead);
      ANode topOfCol = this.head.getCol(1).getRow(x);
      ANode bottomOfCol = this.head.getCol(height).getRow(x);
      colHead.addBetweenCol(bottomOfCol, topOfCol);

      for (int y = 2; y <= height; y += 1) {
        ANode p = this.head.getCol(y).getRow(x);
        p.addBetweenCol(this.head.getCol(y - 1).getRow(x), this.head.getCol(y + 1).getRow(x));
      }
    }
  }

  // Returns the length of a row in this grid
  int rowLen() {
    return this.head.rowLen();
  }

  // Returns the length of a column in this grid
  int colLen() {
    return this.head.colLen();
  }

  // Gets the pixel in position (x, y) with (1, 1) being the top left corner
  // x is the horizontal axis; y is vertical
  ANode get(int x, int y) {
    return this.head.getRow(x).getCol(y);
  }

  // Renders this grid as an image in the given form
  WorldImage render(ImageForm form) {
    ComputedPixelImage img = new ComputedPixelImage(this.rowLen(), this.colLen());
    NodeVertIterator rowSentIterator = new NodeVertIterator(this.get(0, 0));
    int y = 0;
    while (rowSentIterator.hasNext()) {
      NodeHorizIterator rowIterator = new NodeHorizIterator(rowSentIterator.next());
      int x = 0;
      while (rowIterator.hasNext()) {
        ANode pixel = rowIterator.next();
        Color displayColor;
        switch (form) {
          case COLOR:
            displayColor = pixel.color();
            break;
          case ENERGY:
            int rgbVal = (int) (pixel.brightness() * 255);
            displayColor = new Color(rgbVal, rgbVal, rgbVal);
            break;
          case SEAM_WEIGHT:
            // to do
            displayColor = Color.red;
            break;
          default:
            displayColor = Color.black;
            break;
        }
        img.setPixel(x, y, displayColor);
        x += 1;
      }
      y += 1;
    }
    return img;
  }
  
  // Returns a SeamInfo about the lowest-energy seam in this grid in the given direction
  SeamInfo findSeam(SeamDirection direction) {
    boolean isVertical = direction == SeamDirection.VERTICAL;

    ArrayList<SeamInfo> info = new ArrayList<>();

    // Initialize the first row/column
    Iterator<ANode> firstLineIt;
    if (isVertical) {
      firstLineIt = new NodeHorizIterator(this.get(0, 1));
    } else {
      firstLineIt = new NodeVertIterator(this.get(1, 0));
    }

    while (firstLineIt.hasNext()) {
      info.add(new SeamInfo(firstLineIt.next()));
    }
    info.add(0, new SeamInfo(isVertical ? this.get(0, 1) : this.get(1, 0)));
    info.add(new SeamInfo(isVertical ? this.get(0, 1) : this.get(1, 0)));

    // Iterate through each subsequent row/column
    Iterator<ANode> lineIter;
    if (isVertical) {
      NodeVertIterator rowSentIt = new NodeVertIterator(this.get(0, 0));
      rowSentIt.next(); // Skip the first row
      lineIter = rowSentIt;
    } else {
      NodeHorizIterator colSentIt = new NodeHorizIterator(this.get(0, 0));
      colSentIt.next(); // Skip the first column
      lineIter = colSentIt;
    }

    while (lineIter.hasNext()) {
      ArrayList<SeamInfo> nextInfo = new ArrayList<>();
      ANode lineSent = lineIter.next();
      Iterator<ANode> elemIter;

      if (isVertical) {
        elemIter = new NodeHorizIterator(lineSent);
      } else {
        elemIter = new NodeVertIterator(lineSent);
      }

      int idx = 1;
      while (elemIter.hasNext()) {
        SeamInfo bestSeam = info.get(idx).getSmallestWeight(info.get(idx - 1),
                info.get(idx + 1));
        nextInfo.add(new SeamInfo(elemIter.next(), bestSeam));
        idx += 1;
      }
      nextInfo.add(0, new SeamInfo(lineSent, info.get(0)));
      nextInfo.add(new SeamInfo(lineSent, info.get(info.size() - 1)));
      info = nextInfo;
    }

    // Find the minimum weight seam
    SeamInfo bestSoFar = info.get(0);
    for (SeamInfo next : info) {
      bestSoFar = bestSoFar.getSmallerWeight(next);
    }
    return bestSoFar;
  }

  // Removes the given seam from this grid
  // EFFECT: modifies this grid to remove the given seam
  void removeSeam(SeamInfo seam, SeamDirection direction) {
    Iterator<ANode> seamIt = seam.iterator();

    if (direction == SeamDirection.VERTICAL) {
      // Remove vertical seam
      ANode curr = seamIt.next();
      ANode next = seamIt.next();
      curr.removeFromRow(next);
      
      while (seamIt.hasNext()) {
        curr = next;
        next = seamIt.next();
        curr.removeFromRow(next);
      }
      next.removeFromRow();
      
      this.realignColSents();
    } else {
      // Remove horizontal seam
      ANode curr = seamIt.next();
      ANode next = seamIt.next();
      curr.removeFromCol(next);
      
      while (seamIt.hasNext()) {
        curr = next;
        next = seamIt.next();
        curr.removeFromCol(next);
      }
      next.removeFromCol();
      
      this.realignRowSents();
    }
  }

  // Fixes the column sentinels
  // EFFECT: modifies the grid to have the column sentinels
  // properly attached to the last and first rows,
  // removing or creating extra ColSentinels as needed
  void realignColSents() {
    NodeHorizIterator lastRow = new NodeHorizIterator(
            this.head.neighbor(Direction.TOP));
    NodeHorizIterator firstRow = new NodeHorizIterator(
            this.head.neighbor(Direction.BOTTOM));
    NodeHorizIterator sentinelRow = new NodeHorizIterator(this.head);
    while (firstRow.hasNext() && lastRow.hasNext()) {
      if (sentinelRow.hasNext()) {
        sentinelRow.next().addBetweenCol(lastRow.next(), firstRow.next());
      } else {
        ColSentinel newSent = new ColSentinel();
        this.head.addAtRight(newSent);
        newSent.addBetweenCol(lastRow.next(), firstRow.next());
      }
    }

    while (sentinelRow.hasNext()) {
      ANode extra = sentinelRow.next();
      extra.removeFromRow();
    }
  }

  // Fixes the row sentinels
  // EFFECT: modifies the grid to have the column sentinels
  // properly attached to the last and first rows,
  // removing or creating extra RowSentinels as needed
  void realignRowSents() {
    NodeVertIterator rightCol = new NodeVertIterator(
            this.head.neighbor(Direction.LEFT));
    NodeVertIterator leftCol = new NodeVertIterator(
            this.head.neighbor(Direction.RIGHT));
    NodeVertIterator sentinelCol = new NodeVertIterator(this.head);
    while (leftCol.hasNext() && rightCol.hasNext()) {
      if (sentinelCol.hasNext()) {
        sentinelCol.next().addBetweenRow(rightCol.next(), leftCol.next());
      } else {
        RowSentinel newSent = new RowSentinel();
        this.head.addAtBottom(newSent);
        newSent.addBetweenRow(rightCol.next(), leftCol.next());
      }
    }

    while (sentinelCol.hasNext()) {
      ANode extra = sentinelCol.next();
      extra.removeFromCol();
    }
  }

  // Finds, removes, and returns the lowest-energy seam in this grid
  // EFFECT: modifies the grid to remove the lowest-energy seam
  SeamInfo removeLowestEnergySeam(SeamDirection direction) {
    SeamInfo seamInfo = this.findSeam(direction);
    this.removeSeam(seamInfo, direction);
    return seamInfo;
  }
  
  // EFFECT: given a SeamInfo, reattaches all nodes in the SeamInfo into this grid
  // Assumes the seam came from this grid
  void reattachSeam(SeamInfo seam) {
    for (ANode node : seam) {
      node.reattach();
    }
    this.realignColSents();
    this.realignRowSents();
  }
}

// Represents a node in a grid of pixels, with references to its orthogonal neighbors
abstract class ANode {
  ANode up;
  ANode down;
  ANode left;
  ANode right;

  // A helper method for finding the length of a row
  // Accumulates the number of nodes between this node and the end
  int rowLenHelp() {
    return this.right.rowLenHelp() + 1;
  }

  // A helper method for finding the length of a column
  // Accumulates the number of nodes between this node and the end
  int colLenHelp() {
    return this.down.colLenHelp() + 1;
  }

  // Finds the number of nodes in this node's row
  // Should only be called directly on head and row sentinels
  int rowLen() {
    return 0;
  }

  // Finds the number of nodes in this node's column
  // Should only be called directly on head and col sentinels
  int colLen() {
    return 0;
  }

  // Gets the ANode in the same row as this, n elements to the right
  ANode getRow(int n) {
    if (n == 0) {
      return this;
    }

    return this.right.getRow(n - 1);
  }

  // Gets the ANode in the same column as this, n elements down
  ANode getCol(int n) {
    if (n == 0) {
      return this;
    }

    return this.down.getCol(n - 1);
  }

  // Gets the ANode neighboring this ANode in the given direction
  ANode neighbor(Direction dir) {
    switch (dir) {
      case TOP:
        return this.up;
      case TOPRIGHT:
        return this.up.right;
      case RIGHT:
        return this.right;
      case BOTRIGHT:
        return this.down.right;
      case BOTTOM:
        return this.down;
      case BOTLEFT:
        return this.down.left;
      case LEFT:
        return this.left;
      case TOPLEFT:
        return this.up.left;
      default: // should never come to this
        return this;
    }
  }

  // EFFECT: inserts this ANode into a row between the two given ANodes
  void addBetweenRow(ANode left, ANode right) {
    this.left = left;
    left.right = this;
    this.right = right;
    right.left = this;
  }

  // EFFECT: inserts this ANode into a column between the two given ANodes
  void addBetweenCol(ANode up, ANode down) {
    this.up = up;
    up.down = this;
    this.down = down;
    down.up = this;
  }

  // Returns the color of this ANode (non-Pixels are considered black)
  Color color() {
    return Color.black;
  }

  // Returns the brightness of this ANode, which should be between 0 and 1
  // (non-Pixels get a default 0)
  double brightness() {
    return 0;
  }

  // Returns the energy of this ANode (sentinels have 20, more than any pixel can have)
  double energy() {
    return 20;
  }

  // EFFECT: removes this ANode from its row, and prepares the edges
  // for removal from the next row
  void removeFromRow(ANode nextRemoved) {
    // Horizontal connections
    this.left.right = this.right;
    this.right.left = this.left;

    // Vertical connections
    if (nextRemoved == this.neighbor(Direction.TOPLEFT)) {
      // Next node is diagonally above left
      this.up.down = this.left;
      this.left.up = this.up;
    }
    if (nextRemoved == this.neighbor(Direction.TOPRIGHT)) {
      // Next node is diagonally above right
      this.up.down = this.right;
      this.right.up = this.up;
    }
    if (nextRemoved == this.neighbor(Direction.BOTLEFT)) {
      // Next node is diagonally below left
      this.down.up = this.left;
      this.left.down = this.down;
    }
    if (nextRemoved == this.neighbor(Direction.BOTRIGHT)) {
      // Next node is diagonally below right
      this.down.up = this.right;
      this.right.down = this.down;
    }
  }

  // EFFECT: removes this ANode from its row
  void removeFromRow() {
    this.left.right = this.right;
    this.right.left = this.left;
  }

  // EFFECT: removes this ANode from its column, and prepares the edges
  // for removal from the next column
  void removeFromCol(ANode nextRemoved) {
    // Vertical connections
    this.up.down = this.down;
    this.down.up = this.up;

    // Horizontal connections
    if (nextRemoved == this.neighbor(Direction.TOPLEFT)) {
      // Next node is diagonally above left
      this.left.right = this.up;
      this.up.left = this.left;
    }
    if (nextRemoved == this.neighbor(Direction.TOPRIGHT)) {
      // Next node is diagonally above right
      this.right.left = this.up;
      this.up.right = this.right;
    }
    if (nextRemoved == this.neighbor(Direction.BOTLEFT)) {
      // Next node is diagonally below left
      this.left.right = this.down;
      this.down.left = this.left;
    }
    if (nextRemoved == this.neighbor(Direction.BOTRIGHT)) {
      // Next node is diagonally below right
      this.right.left = this.down;
      this.down.right = this.right;
    }
  }

  // EFFECT: removes this ANode from its column
  void removeFromCol() {
    this.up.down = this.down;
    this.down.up = this.up;
  }
  
  // EFFECT: (for when this node has been removed from a grid)
  // reconnects this node's neighbors to this
  void reattach() {
    this.up.down = this;
    this.down.up = this;
    this.left.right = this;
    this.right.left = this;
  }
}

// Represents the head of the grid
class HeadSentinel extends ANode {
  HeadSentinel() {
    this.up = this;
    this.down = this;
    this.left = this;
    this.right = this;
  }

  // Returns the length of the row of this HeadSentinel
  int rowLen() {
    return this.down.rowLen();
  }

  // Returns the length of the column of this HeadSentinel
  int colLen() {
    return this.right.colLen();
  }

  // Adds the given ColSentinel to the right of the connections of this HeadSentinel
  // EFFECT: adds the given ColSentinel to the right of this HeadSentinel
  void addAtRight(ColSentinel p) {
    p.addBetweenRow(this.left, this);
  }

  // Adds the given RowSentinel to the bottom of the connections of this HeadSentinel
  // EFFECT: adds the given RowSentinel to the bottom of this HeadSentinel
  void addAtBottom(RowSentinel p) {
    p.addBetweenCol(this.up, this);
  }
}

// Represents the head of a row
class RowSentinel extends ANode {
  RowSentinel() {
    this.up = this;
    this.down = this;
    this.left = this;
    this.right = this;
  }

  // Returns the length of the row of this RowSentinel
  int rowLen() {
    return this.right.rowLenHelp();
  }

  // Helps return the length of the row of this RowSentinel
  int rowLenHelp() {
    return 0;
  }

  // Adds the given Pixel to the right of the connections of this RowSentinel
  void addAtRight(Pixel p) {
    p.addBetweenRow(this.left, this);
  }
}

// Represents the head of a column
class ColSentinel extends ANode {
  ColSentinel() {
    this.up = this;
    this.down = this;
    this.left = this;
    this.right = this;
  }

  // Returns the length of the column of this ColSentinel
  int colLen() {
    return this.down.colLenHelp();
  }

  // Helps return the length of the column of this ColSentinel
  int colLenHelp() {
    return 0;
  }

  // Adds the given Pixel to the bottom of the connections of this ColSentinel
  void addAtBottom(Pixel p) {
    p.addBetweenCol(this.up, this);
  }
}

// Represents a pixel
class Pixel extends ANode {
  Color color;

  Pixel(Color color) {
    this.color = color;
    this.up = this;
    this.down = this;
    this.left = this;
    this.right = this;
  }

  // Returns the color of this Pixel
  Color color() {
    return this.color;
  }

  // Returns the brightness of this Pixel, a value between 0 and 1
  double brightness() {
    return (this.color.getRed() + this.color.getGreen() + this.color.getBlue()) / 3.0 / 255.0;
  }

  // Returns the energy of this Pixel
  double energy() {
    double horizEnergy = this.neighbor(Direction.TOPLEFT).brightness()
            + 2 * this.neighbor(Direction.LEFT).brightness()
            + this.neighbor(Direction.BOTLEFT).brightness()
            - this.neighbor(Direction.TOPRIGHT).brightness()
            - 2 * this.neighbor(Direction.RIGHT).brightness()
            - this.neighbor(Direction.BOTRIGHT).brightness();
    double vertEnergy = this.neighbor(Direction.TOPLEFT).brightness()
            + 2 * this.neighbor(Direction.TOP).brightness()
            + this.neighbor(Direction.TOPRIGHT).brightness()
            - this.neighbor(Direction.BOTLEFT).brightness()
            - 2 * this.neighbor(Direction.BOTTOM).brightness()
            - this.neighbor(Direction.BOTRIGHT).brightness();
    return Math.sqrt(horizEnergy * horizEnergy + vertEnergy * vertEnergy);
  }
}

// A vertical iterator for ANodes, running downward through connections
// until it returns to the given node; never returns the given node
class NodeVertIterator implements Iterator<ANode> {
  ANode start;
  ANode current;

  NodeVertIterator(ANode start) {
    this.start = start;
    this.current = start.down;
  }

  // Has this not yet returned to the starting node?
  public boolean hasNext() {
    return current != start;
  }

  // Gets the next node in the column
  // EFFECT: moves to the node below the current node
  public ANode next() {
    if (!this.hasNext()) {
      throw new NoSuchElementException();
    }
    this.current = this.current.down;
    return this.current.up;
  }
}

// A vertical iterator for ANodes, running rightward through connections
// until it returns to the given node; never given the starting node
class NodeHorizIterator implements Iterator<ANode> {
  ANode start;
  ANode current;

  NodeHorizIterator(ANode start) {
    this.start = start;
    this.current = start.right;
  }

  // Has this not yet returned to the starting node?
  public boolean hasNext() {
    return current != start;
  }

  // Gets the next node in the row
  // EFFECT: moves to the node right of the current node
  public ANode next() {
    if (!this.hasNext()) {
      throw new NoSuchElementException();
    }
    this.current = this.current.right;
    return this.current.left;
  }
}

// Represents information about a partial seam that ends at the stored node
class SeamInfo implements Iterable<ANode> {
  ANode pixel;
  double totalWeight;
  SeamInfo cameFrom;

  SeamInfo(ANode pixel) {
    this.pixel = pixel;
    this.totalWeight = pixel.energy();
    this.cameFrom = null;
  }

  SeamInfo(ANode pixel, SeamInfo cameFrom) {
    this.pixel = pixel;
    this.cameFrom = cameFrom;
    this.totalWeight = cameFrom.totalWeight + pixel.energy();
  }

  // Returns the SeamInfo between this and the given with the smaller totalWeight (winning ties)
  SeamInfo getSmallerWeight(SeamInfo other) {
    if (other.totalWeight < this.totalWeight) {
      return other;
    } else {
      return this;
    }
  }

  // Returns the SeamInfo between this and the two given
  // with the smallest totalWeight (ties broken leftward)
  SeamInfo getSmallestWeight(SeamInfo left, SeamInfo right) {
    return left.getSmallerWeight(this).getSmallerWeight(right);
  }
  
  // Returns an iterator that goes through the cameFrom links until there are no more,
  // starting from this, returning the stored ANodes
  public Iterator<ANode> iterator() {
    return new SeamInfoIterator(this);
  }
}

// Iterates backwards through a SeamInfo, returning the next node along
class SeamInfoIterator implements Iterator<ANode> {
  SeamInfo seam;

  SeamInfoIterator(SeamInfo seam) {
    this.seam = seam;
  }

  // Is this not yet at the end of the seam?
  public boolean hasNext() {
    return this.seam != null;
  }

  // Gets the next node in the seam
  // EFFECT: moves to the next SeamInfo in the seam
  public ANode next() {
    if (!this.hasNext()) {
      throw new NoSuchElementException();
    }
    ANode pixel = this.seam.pixel;
    this.seam = this.seam.cameFrom;
    return pixel;
  }

}

// World class for big bang
class SeamCarver extends World {
  PixelGrid grid;
  boolean paused;
  CarveMode currentMode;
  ImageForm currectImageForm;
  // Removed seams, with the most recent at the end
  ArrayList<SeamInfo> removed;

  SeamCarver(PixelGrid grid) {
    this.grid = grid;
    this.paused = false;
    this.currentMode = CarveMode.RANDOM; // Random removal is default starting mode
    this.currectImageForm = ImageForm.COLOR; // Original color is default render type
    this.removed = new ArrayList<>();
  }

  SeamCarver(String fileName) {
    this(new PixelGrid(fileName));
  }

  // Draws the image
  public WorldScene makeScene() {
    WorldImage img = this.grid.render(this.currectImageForm);
    int width = (int) img.getWidth();
    int height = (int) img.getHeight();
    WorldScene canvas = new WorldScene(width, height);
    canvas.placeImageXY(img, (width / 2), (height / 2));
    return canvas;
  }

  // Runs every tick
  // If the world is not paused, removes the lowest-energy seam in the image
  // in the stored direction (and chooses randomly if RANDOM)
  public void onTick() {
    if (this.paused) {
      return;
    }
    
    if (this.currentMode == CarveMode.UNDO) {
      if (this.removed.size() > 0) {
        int lastIndex = this.removed.size() - 1;
        SeamInfo lastRemoved = this.removed.get(lastIndex);
        this.grid.reattachSeam(lastRemoved);
        this.removed.remove(lastIndex);
      }
    }
    else {
      SeamDirection direction;
      if (this.currentMode == CarveMode.HORIZONTAL) {
        direction = SeamDirection.HORIZONTAL;
      }
      else if (this.currentMode == CarveMode.VERTICAL) {
        direction = SeamDirection.VERTICAL;
      }
      // Random case, which should be the only other possibility
      else {
        direction = Math.random() < 0.5 ? SeamDirection.VERTICAL : SeamDirection.HORIZONTAL;
      }
      SeamInfo removedSeam = this.grid.removeLowestEnergySeam(direction);
      this.removed.add(removedSeam);
    }
  }

  // Responds to key presses
  public void onKeyEvent(String key) {
    switch (key) {
      // (Un)pausing
      case " ":
        this.paused = !this.paused;
        break;
        
      // Mode selection
      case "v":
        this.currentMode = CarveMode.VERTICAL;
        break;
      case "h":
        this.currentMode = CarveMode.HORIZONTAL;
        break;
      case "r":
        this.currentMode = CarveMode.RANDOM;
        break;
      case "u":
        this.currentMode = CarveMode.UNDO;
        break;
        
      // Render form selection
      case "c":
        this.currectImageForm = ImageForm.COLOR;
        break;
      case "e":
        this.currectImageForm = ImageForm.ENERGY;
        break;
      case "w":
        this.currectImageForm = ImageForm.SEAM_WEIGHT;
        break;
        
      default: // Do nothing for any other key
        break;
    }
  }

  // Ends the world when it becomes meaninglessly small
  public boolean shouldWorldEnd() {
    return this.grid.rowLen() <= 1 || this.grid.colLen() <= 1;
  }
}

// Represents the 8 directions a Pixel may have neighbors in
enum Direction {
  TOP, TOPRIGHT, RIGHT, BOTRIGHT, BOTTOM, BOTLEFT, LEFT, TOPLEFT
}

// Represents the two possible directions a seam may go
// (random selects randomly each time)
enum SeamDirection {
  VERTICAL, HORIZONTAL
}

// Represents the different modes of operation of the Seam Carver
enum CarveMode {
  RANDOM, VERTICAL, HORIZONTAL, UNDO
}

// Represents the different types of ways the image can be rendered:
// with pixels showing their real color, their energy,
// or the total weight of the seam ending there
enum ImageForm {
  COLOR, ENERGY, SEAM_WEIGHT
}

class ExamplesSeam {
  // Testing basic node operations:
  // (both addBetween), (both) addAtBottom, (both) addAtRight, neighbor,
  // (all) length (and lengthHelp), getRow, getCol, get(x, y)
  void testNodes(Tester t) {
    HeadSentinel head = new HeadSentinel();
    RowSentinel row1 = new RowSentinel();
    RowSentinel row2 = new RowSentinel();
    ColSentinel col1 = new ColSentinel();
    Pixel pixel1 = new Pixel(new Color(255, 0, 0));
    Pixel pixel2 = new Pixel(new Color(255, 255, 255));
    head.addAtBottom(row1);
    head.addAtBottom(row2);
    head.addAtRight(col1);
    row1.addAtRight(pixel1);
    row2.addAtRight(pixel2);
    col1.addAtBottom(pixel1);
    col1.addAtBottom(pixel2);
    t.checkExpect(pixel1.down, pixel2);
    t.checkExpect(head.down.down, row2);
    t.checkExpect(pixel1.neighbor(Direction.TOPLEFT), head);
    t.checkExpect(pixel2.neighbor(Direction.RIGHT), row2);
    PixelGrid grid = new PixelGrid(head);
    t.checkExpect(row1.rowLen(), 1);
    t.checkExpect(col1.colLen(), 2);
    t.checkExpect(head.rowLen(), 1);
    t.checkExpect(head.colLen(), 2);
    t.checkExpect(head.getCol(4), row1);
    t.checkExpect(pixel1.getRow(5), row1);
    t.checkExpect(grid.rowLen(), 1);
    t.checkExpect(grid.colLen(), 2);
    t.checkExpect(grid.get(1, 2), pixel2);
  }

  // Testing grid construction from a file
  void testImageConstruction(Tester t) {
    ComputedPixelImage smallImage = new ComputedPixelImage(3, 3);
    smallImage.setPixel(0, 0, Color.red);
    smallImage.setPixel(1, 0, Color.green);
    smallImage.setPixel(2, 0, Color.blue);
    smallImage.setPixel(0, 1, Color.yellow);
    smallImage.setPixel(1, 1, Color.magenta);
    smallImage.setPixel(2, 1, Color.cyan);
    smallImage.setPixel(0, 2, Color.black);
    smallImage.setPixel(1, 2, Color.white);
    smallImage.setPixel(2, 2, Color.orange);
    smallImage.saveImage("smallTest.png");

    // Create a grid from the image
    PixelGrid grid = new PixelGrid("smallTest.png");

    // Test dimensions
    t.checkExpect(grid.rowLen(), 3);
    t.checkExpect(grid.colLen(), 3);

    // Test horizontal pixels
    t.checkExpect(grid.get(1, 1).right, grid.get(2, 1));
    t.checkExpect(grid.get(2, 1).left, grid.get(1, 1));
    t.checkExpect(grid.get(3, 1).right, grid.get(0, 1));  // Wraps around

    // Test vertical pixels
    t.checkExpect(grid.get(1, 1).down, grid.get(1, 2));
    t.checkExpect(grid.get(1, 2).up, grid.get(1, 1));
    t.checkExpect(grid.get(1, 3).down, grid.get(1, 0));  // Wraps around

    // Test diagonal access
    t.checkExpect(grid.get(2, 2).neighbor(Direction.TOPLEFT), grid.get(1, 1));
    t.checkExpect(grid.get(1, 1).neighbor(Direction.BOTRIGHT), grid.get(2, 2));
  }

  // Test image 1: diagonal stripes
  void makeTestImage() {
    ArrayList<Color> colors = new ArrayList<>(
            Arrays.asList(Color.red, Color.blue, Color.green, Color.yellow));
    ComputedPixelImage img = new ComputedPixelImage(8, 11);
    for (int x = 0; x < 8; x += 1) {
      for (int y = 0; y < 11; y += 1) {
        img.setPixel(x, y, colors.get((2 * x + y) % 4));
      }
    }
    img.saveImage("test.png");
  }

  // Testing grid constructor more
  void testGridConstruction(Tester t) {
    this.makeTestImage();
    ArrayList<Color> colors = new ArrayList<>(
            Arrays.asList(Color.red, Color.blue, Color.green, Color.yellow));
    PixelGrid grid = new PixelGrid("test.png");
    for (int x = 1; x <= 8; x += 1) {
      for (int y = 1; y <= 11; y += 1) {
        ANode pixel = grid.get(x, y);
        t.checkExpect(pixel.up.down, pixel);
        t.checkExpect(pixel.down.up, pixel);
        t.checkExpect(pixel.left.right, pixel);
        t.checkExpect(pixel.right.left, pixel);
        t.checkExpect(pixel.color(), colors.get((2 * x + y - 3) % 4));
      }
    }
  }

  // Testing brightness and energy
  void testEnergy(Tester t) {
    this.makeTestImage();
    PixelGrid grid = new PixelGrid("test.png");
    t.checkExpect(grid.get(1, 1).brightness(), 255.0 / 3 / 255);
    t.checkExpect(grid.get(1, 1).energy(), Math.sqrt(32.0 / 9));
    t.checkInexact(grid.get(2, 2).energy(), 0.0, 0.001);
  }

  // Testing iterators
  void testIterators(Tester t) {
    this.makeTestImage();
    ANode head = new PixelGrid("test.png").head;
    NodeVertIterator vIt = new NodeVertIterator(head);
    t.checkExpect(vIt.next(), head.down);
    NodeHorizIterator hIt = new NodeHorizIterator(vIt.next());
    t.checkExpect(hIt.next(), head.down.down.right);
  }

  // Test image 2: random colors
  void makeTestImage2() {
    ArrayList<ArrayList<Integer>> colors = new ArrayList<>(Arrays.asList(
            new ArrayList<Integer>(Arrays.asList(52, 123, 176)),
            new ArrayList<Integer>(Arrays.asList(10, 71, 105)),
            new ArrayList<Integer>(Arrays.asList(16, 35, 96)),
            new ArrayList<Integer>(Arrays.asList(50, 192, 22)),
            new ArrayList<Integer>(Arrays.asList(161, 176, 224)),
            new ArrayList<Integer>(Arrays.asList(141, 206, 253)),
            new ArrayList<Integer>(Arrays.asList(57, 136, 176)),
            new ArrayList<Integer>(Arrays.asList(22, 129, 155)),
            new ArrayList<Integer>(Arrays.asList(63, 82, 178)),
            new ArrayList<Integer>(Arrays.asList(131, 192, 225)),
            new ArrayList<Integer>(Arrays.asList(75, 110, 125)),
            new ArrayList<Integer>(Arrays.asList(7, 134, 202)),
            new ArrayList<Integer>(Arrays.asList(91, 111, 195)),
            new ArrayList<Integer>(Arrays.asList(65, 131, 249)),
            new ArrayList<Integer>(Arrays.asList(229, 243, 250)),
            new ArrayList<Integer>(Arrays.asList(84, 167, 227))));
    ComputedPixelImage img = new ComputedPixelImage(4, 4);
    for (int x = 0; x < 4; x += 1) {
      for (int y = 0; y < 4; y += 1) {
        img.setPixel(x, y, new Color(colors.get(x + 4 * y).get(0),
                colors.get(x + 4 * y).get(1), colors.get(x + 4 * y).get(2)));
      }
    }
    img.saveImage("test2.png");
  }

  // Testing findSeam for vertical seam
  void testFindVerticalSeam(Tester t) {
    this.makeTestImage2();
    PixelGrid grid = new PixelGrid("test2.png");
    SeamInfo step1 = new SeamInfo(grid.get(4, 1));
    SeamInfo step2 = new SeamInfo(grid.get(3, 2), step1);
    SeamInfo step3 = new SeamInfo(grid.get(2, 3), step2);
    SeamInfo step4 = new SeamInfo(grid.get(3, 4), step3);
    t.checkExpect(grid.findSeam(SeamDirection.VERTICAL), step4);
  }

  // Test image 2, but without its lowest-energy vertical seam
  void makeTestImage2Condensed() {
    ArrayList<ArrayList<Integer>> colors = new ArrayList<>(Arrays.asList(
            new ArrayList<Integer>(Arrays.asList(52, 123, 176)),
            new ArrayList<Integer>(Arrays.asList(10, 71, 105)),
            new ArrayList<Integer>(Arrays.asList(16, 35, 96)),
            new ArrayList<Integer>(Arrays.asList(161, 176, 224)),
            new ArrayList<Integer>(Arrays.asList(141, 206, 253)),
            new ArrayList<Integer>(Arrays.asList(22, 129, 155)),
            new ArrayList<Integer>(Arrays.asList(63, 82, 178)),
            new ArrayList<Integer>(Arrays.asList(75, 110, 125)),
            new ArrayList<Integer>(Arrays.asList(7, 134, 202)),
            new ArrayList<Integer>(Arrays.asList(91, 111, 195)),
            new ArrayList<Integer>(Arrays.asList(65, 131, 249)),
            new ArrayList<Integer>(Arrays.asList(84, 167, 227))));
    ComputedPixelImage img = new ComputedPixelImage(3, 4);
    for (int x = 0; x < 3; x += 1) {
      for (int y = 0; y < 4; y += 1) {
        img.setPixel(x, y, new Color(colors.get(x + 3 * y).get(0),
                colors.get(x + 3 * y).get(1), colors.get(x + 3 * y).get(2)));
      }
    }
    img.saveImage("test2c.png");
  }

  // Testing removeFromRow
  void testRemoveFromRow(Tester t) {
    ANode p1 = new Pixel(Color.red);
    ANode p2 = new Pixel(Color.blue);
    ANode p3 = new Pixel(Color.green);
    p2.addBetweenRow(p1, p3);
    t.checkExpect(p1.right, p2);
    t.checkExpect(p3.left, p2);
    p2.removeFromRow();
    t.checkExpect(p1.right, p3);
    t.checkExpect(p3.left, p1);

    p2.addBetweenRow(p1, p3);
    ANode p4 = new Pixel(Color.magenta);
    ANode p5 = new Pixel(Color.cyan);
    ANode p6 = new Pixel(Color.yellow);
    p5.addBetweenRow(p4, p6);
    p4.addBetweenCol(p1, p1);
    p5.addBetweenCol(p2, p2);
    p6.addBetweenCol(p3, p3);
    t.checkExpect(p1.up, p4);
    t.checkExpect(p5.down, p2);
    p2.removeFromRow(p4);
    t.checkExpect(p1.up, p5);
    t.checkExpect(p5.down, p1);
  }

  // Testing realignColSents
  void testRealignCol(Tester t) {
    // Making a grid with an extra ColSent
    HeadSentinel head = new HeadSentinel();
    RowSentinel r1 = new RowSentinel();
    RowSentinel r2 = new RowSentinel();
    head.addAtBottom(r1);
    head.addAtBottom(r2);

    ColSentinel c1 = new ColSentinel();
    ColSentinel c2 = new ColSentinel();
    ColSentinel cExtra = new ColSentinel();
    Pixel p1 = new Pixel(Color.red);
    Pixel p2 = new Pixel(Color.blue);
    Pixel p3 = new Pixel(Color.green);
    Pixel p4 = new Pixel(Color.yellow);

    head.addAtRight(c1);
    head.addAtRight(c2);
    head.addAtRight(cExtra);
    r1.addAtRight(p1);
    r1.addAtRight(p2);
    r2.addAtRight(p3);
    r2.addAtRight(p4);

    p1.addBetweenCol(c1, p3);
    p3.addBetweenCol(p1, c1);
    p2.addBetweenCol(c2, p4);
    p4.addBetweenCol(p2, cExtra);

    PixelGrid grid = new PixelGrid(head);
    grid.realignColSents();
    // Extra ColSent should be gone now, and columns should be straight
    t.checkExpect(head.right.right.right, head);
    t.checkExpect(c1.down.down.down, c1);
    t.checkExpect(c2.down.down.down, c2);
    
    // Removing a ColSent
    head.right.removeFromCol();
    head.right.removeFromRow();
    t.checkExpect(head.right.right, head);
    
    // Calling it now should put it back
    grid.realignColSents();
    t.checkExpect(head.right.right.right, head);
  }

  // Testing removeLowestEnergySeam and its helpers for vertical seams
  void testRemoveVerticalSeam(Tester t) {
    this.makeTestImage2();
    this.makeTestImage2Condensed();
    PixelGrid grid = new PixelGrid("test2.png");
    PixelGrid condensed = new PixelGrid("test2c.png");
    grid.removeLowestEnergySeam(SeamDirection.VERTICAL);
    t.checkExpect(grid, condensed);
  }
  
  // Testing reattachSeam (and reattach)
  void testReattach(Tester t) {
    this.makeTestImage2();
    PixelGrid grid1 = new PixelGrid("test2.png");
    PixelGrid grid2 = new PixelGrid("test2.png");
    t.checkExpect(grid1, grid2);
    SeamInfo removedSeam = grid1.removeLowestEnergySeam(SeamDirection.VERTICAL);
    t.checkFail(grid1, grid2);
    grid1.reattachSeam(removedSeam);
    t.checkExpect(grid1, grid2);
  }

  // Testing render color
  void testRender(Tester t) {
    ArrayList<Color> colors = new ArrayList<>(
            Arrays.asList(Color.red, Color.blue, Color.green, Color.yellow));
    ComputedPixelImage img = new ComputedPixelImage(8, 11);
    for (int x = 0; x < 8; x += 1) {
      for (int y = 0; y < 11; y += 1) {
        img.setPixel(x, y, colors.get((2 * x + y) % 4));
      }
    }
    PixelGrid grid = new PixelGrid("test.png");
    t.checkExpect(grid.render(ImageForm.COLOR), img);
  }

  void testBigBang(Tester t) {
    // balloons.png is the first image on the assignment page
    SeamCarver w = new SeamCarver("balloons.png");
    w.bigBang(800, 343, 0.05);
  }
}