import java.util.*;
import java.awt.Color;
import javalib.worldimages.*;
import tester.*;


// Represents a maze
// Spaces in the maze are numbered left-to-right then top-to-bottom,
// starting from 1 in the top-left corner
// Edges between spaces are numbered so that horizontal connections are positive,
// vertical connections are negative, and the magnitude is
// the number of the upper or left space connected.
class Maze {
  private final int width;
  private final int height;
  private final ArrayList<Integer> paths;

  // Constructs a maze with a given width, height, and paths
  Maze(int width, int height, ArrayList<Integer> paths) {
    this.width = width;
    this.height = height;
    this.paths = paths;
  }

  // Constructs a maze with a given width and height
  Maze(int width, int height) {
    this.width = width;
    this.height = height;
    this.paths = this.constructPaths();
  }

  // Constructs a maze with a given width, height, and vertical bias
  Maze(int width, int height, double bias) {
    this.width = width;
    this.height = height;
    this.paths = this.constructPaths(bias);
  }

  // Returns a new maze with the same dimensions as this maze
  Maze newMaze(double vertBias) {
    return new Maze(this.width, this.height, vertBias);
  }

  // Constructs paths using Kruskal's with no vertical or horizontal bias
  private ArrayList<Integer> constructPaths() {
    return this.constructPaths(0.5);
  }

  // Constructs paths using Kruskal's with a given vertical bias
  // The bias should be between 0 and 1 (0 all horizontal, 1 all vertical)
  private ArrayList<Integer> constructPaths(double bias) {
    HashMap<Integer, Double> edgeToWeight = new HashMap<>();

    // Horizontal edges
    for (int row = 1; row <= height; row += 1) {
      for (int col = 1; col < width; col += 1) {
        edgeToWeight.put((row - 1) * width + col, Math.random() * bias);
      }
    }

    // Vertical edges
    for (int row = 1; row < height; row += 1) {
      for (int col = 1; col <= width; col += 1) {
        edgeToWeight.put(-((row - 1) * width + col), Math.random() * (1 - bias));
      }
    }

    return this.kruskal(edgeToWeight);
  }

  // Kruskal's
  private ArrayList<Integer> kruskal(HashMap<Integer, Double> edgeToWeight) {
    HashMap<Integer, Integer> representatives = new HashMap<>();
    int numCells = this.width * this.height;

    // Initialize representatives
    for (int i = 1; i <= numCells; i += 1) {
      representatives.put(i, i);
    }

    ArrayList<Integer> edgesInTree = new ArrayList<>();
    ArrayList<Integer> worklist = this.sortEdges(edgeToWeight);

    // Union find
    while (edgesInTree.size() < numCells - 1 && !worklist.isEmpty()) {
      int cheapestEdge = worklist.remove(0);

      // Find two cells connected by this edge
      int cell1;
      int cell2;
      if (cheapestEdge > 0) { // horizontal
        cell1 = cheapestEdge;
        cell2 = cheapestEdge + 1;
      } else { // vertical
        cell1 = -cheapestEdge;
        cell2 = -cheapestEdge + this.width;
      }

      // Find representatives
      int cell1Rep = find(representatives, cell1);
      int cell2Rep = find(representatives, cell2);

      // If reps are different, they aren't connected
      if (cell1Rep != cell2Rep) {
        edgesInTree.add(cheapestEdge);
        // Union
        representatives.put(cell1Rep, cell2Rep);
      } // Discard
    }

    return edgesInTree;
  }

  // Find the representative of a cell
  private int find(HashMap<Integer, Integer> representatives, int cell) {
    if (representatives.get(cell) == cell) {
      return cell;
    } else {
      // Without path compression just return find(representatives, representatives.get(cell))
      // With path compression, find rep, update this cell to point to the rep -> flatten tree
      int rep = find(representatives, representatives.get(cell));
      representatives.put(cell, rep);
      return rep;
    }
  }

  // Sort edges by edge weight
  private ArrayList<Integer> sortEdges(HashMap<Integer, Double> edgeToWeight) {
    ArrayList<Integer> sortedEdges = new ArrayList<>(edgeToWeight.keySet());

    // Sort edges
    sortedEdges.sort(new EdgeComparator(edgeToWeight));

    return sortedEdges;
  }

  // Render this maze
  WorldImage render(ArrayList<Integer> cellsSeen, ArrayList<Integer> cellsInPath,
                    Optional<Integer> playerPos, int cellSize, boolean showVisited, int edgesShown,
                    HashMap<Integer, Integer> distances, int colorMode) {
    Color cellColor = Color.gray;
    Color wallColor = Color.darkGray;
    Color startColor = Color.green;
    Color endColor = Color.magenta;
    Color seenColor = Color.cyan;
    Color pathColor = Color.blue;
    Color playerColor = Color.orange;

    ComputedPixelImage cells = new ComputedPixelImage(
            this.width * cellSize, this.height * cellSize);

    // Apply distance-based coloring if color mode is active
    if (colorMode > 0 && distances != null && !distances.isEmpty()) {
      // Find max distance for normalization
      int maxDistance = 0;
      for (int dist : distances.values()) {
        maxDistance = Math.max(maxDistance, dist);
      }

      int mazeSize = this.width * this.height;
      // Color each cell based on its distance
      for (int cell = 1; cell <= mazeSize; cell += 1) {
        Posn cellPos = this.getCellPosition(cell);

        Color distColor = distanceToColor(distances.get(cell), maxDistance);
        cells.setPixels((cellPos.x - 1) * cellSize, (cellPos.y - 1) * cellSize,
                cellSize, cellSize, distColor);
      }
    } else {
      // Default coloring
      cells.setPixels(0, 0, this.width * cellSize, this.height * cellSize, cellColor);
    }

    // Start and end cells
    cells.setPixels(0, 0, cellSize, cellSize, startColor);
    cells.setPixels((this.width - 1) * cellSize, (this.height - 1) * cellSize,
            cellSize, cellSize, endColor);

    // Set seen/path cell colors
    if (showVisited) {
      for (int cell : cellsSeen) {
        Posn cellPos = this.getCellPosition(cell);
        cells.setPixels((cellPos.x - 1) * cellSize, (cellPos.y - 1) * cellSize,
                cellSize, cellSize, seenColor);
      }
    }

    //
    for (int cell : cellsInPath) {
      Posn cellPos = this.getCellPosition(cell);
      cells.setPixels((cellPos.x - 1) * cellSize, (cellPos.y - 1) * cellSize,
              cellSize, cellSize, pathColor);
    }

    // Colors player position, if manually solving
    if (playerPos.isPresent()) {
      Posn cellPos = this.getCellPosition(playerPos.get());
      cells.setPixels((cellPos.x - 1) * cellSize, (cellPos.y - 1) * cellSize,
              cellSize, cellSize, playerColor);
    }

    ComputedPixelImage walls = new ComputedPixelImage(
            this.width * cellSize, this.height * cellSize);

    // Drawing all possible walls
    for (int row = 0; row < this.height; row += 1) {
      for (int col = 0; col < this.width; col += 1) {
        walls.setPixels(col * cellSize, row * cellSize, cellSize, 1, wallColor);
        walls.setPixels(col * cellSize, row * cellSize, 1, cellSize, wallColor);
        walls.setPixels(col * cellSize, (row + 1) * cellSize - 1, cellSize, 1, wallColor);
        walls.setPixels((col + 1) * cellSize - 1, row * cellSize, 1, cellSize, wallColor);
      }
    }

    // Remove walls where cells are connected, limited by the edgesShown
    for (int i = 0; i < Math.min(edgesShown, paths.size()); i += 1) {
      int edge = paths.get(i);
      int cell = Math.abs(edge);

      int cellX = getCellPosition(cell).x;
      int cellY = getCellPosition(cell).y;

      // Vertical wall
      if (edge > 0) {
        walls.setPixels(cellX * cellSize - 1, (cellY - 1) * cellSize + 1,
                2, cellSize - 2, new Color(0, 0, 0, 0));
      }
      // Horizontal wall
      else {
        walls.setPixels((cellX - 1) * cellSize + 1, cellY * cellSize - 1,
                cellSize - 2, 2, new Color(0, 0, 0, 0));
      }
    }

    WorldImage maze = new OverlayImage(walls, cells);
    return new FrameImage(maze, wallColor);
  }

  // Convert the given distance to a color
  private Color distanceToColor(int distance, int maxDistance) {
    // Prevent division by zero
    if (maxDistance == 0) {
      return new Color(255, 0, 0); // All red if max is 0
    }

    double normalized = Math.min(1.0, (double) distance / maxDistance);

    // Red (close) to blue (far) gradient
    int red = (int) (255 * (1 - normalized));
    int blue = (int) (255 * normalized);

    return new Color(red, 0, blue);
  }

  // How many paths does this maze have?
  int getPathCount() {
    return this.paths.size();
  }


  // Finds a cells x and y (one-based) position
  Posn getCellPosition(int cell) {
    int cellX = (cell - 1) % this.width + 1;
    int cellY = (cell - 1) / this.width + 1;

    return new Posn(cellX, cellY);
  }

  // Gets the neighboring cells that are connected to the given cell
  ArrayList<Integer> getNeighbors(int cell) {
    ArrayList<Integer> neighbors = new ArrayList<>();

    if (this.getNeighbor(cell, Direction.UP).isPresent()) {
      neighbors.add(this.getNeighbor(cell, Direction.UP).get());
    }
    if (this.getNeighbor(cell, Direction.DOWN).isPresent()) {
      neighbors.add(this.getNeighbor(cell, Direction.DOWN).get());
    }
    if (this.getNeighbor(cell, Direction.LEFT).isPresent()) {
      neighbors.add(this.getNeighbor(cell, Direction.LEFT).get());
    }
    if (this.getNeighbor(cell, Direction.RIGHT).isPresent()) {
      neighbors.add(this.getNeighbor(cell, Direction.RIGHT).get());
    }

    return neighbors;
  }

  // Finds the given cells neighbor in the given direction
  Optional<Integer> getNeighbor(int cell, Direction d) {
    int row = this.getCellPosition(cell).y;
    int col = this.getCellPosition(cell).x;

    switch (d) {
      case UP:
        if (row > 1) {
          int above = cell - this.width;
          if (this.paths.contains(-above)) {
            return Optional.of(above);
          }
        }
        break;
      case DOWN:
        if (row < this.height) {
          if (this.paths.contains(-cell)) {
            return Optional.of(cell + this.width);
          }
        }
        break;
      case LEFT:
        if (col > 1) {
          if (this.paths.contains(cell - 1)) {
            return Optional.of(cell - 1);
          }
        }
        break;
      case RIGHT:
        if (col < this.width) {
          if (this.paths.contains(cell)) {
            return Optional.of(cell + 1);
          }
        }
        break;
      default:
        break; // should never reach here
    }
    return Optional.empty();
  }

  // Is a move from this cell in the given Direction valid in this maze?
  boolean validMove(int cell, Direction d) {
    Optional<Integer> neighbor = this.getNeighbor(cell, d);

    if (neighbor.isEmpty()) {
      return false;
    }

    int neighborNum = neighbor.get();

    // Magnitude
    int mag = Math.min(cell, neighborNum);

    // Sign
    int sign;

    if (Math.abs(cell - neighborNum) == 1) {
      sign = 1;
    } else {
      sign = -1;
    }

    int edge = mag * sign;
    return this.paths.contains(edge);
  }

  // Find the ending cell of this maze
  int getEnd() {
    return this.width * this.height;
  }
}

// Represents a comparator for edges
class EdgeComparator implements Comparator<Integer> {
  private final HashMap<Integer, Double> weights;

  EdgeComparator(HashMap<Integer, Double> weights) {
    this.weights = weights;
  }

  public int compare(Integer edge1, Integer edge2) {
    if (weights.get(edge1) > weights.get(edge2)) {
      return 1;
    } else if (weights.get(edge1) < weights.get(edge2)) {
      return -1;
    } else {
      return 0;
    }
  }
}

// Represents the directions of arrow keys
enum Direction {
  LEFT, RIGHT, UP, DOWN;
}

// Represents a Deque
class Deque<T> {
  private final Sentinel<T> header;

  Deque() {
    this.header = new Sentinel<T>();
  }

  // Returns the number of items in this Deque (excluding the sentinel)
  int size() {
    return this.header.size();
  }

  // EFFECT: inserts the given value at the front of the Deque
  void addToHead(T value) {
    this.header.addToHead(value);
  }

  // EFFECT: inserts the given value at the back of the Deque
  void addToTail(T value) {
    this.header.addToTail(value);
  }

  // Returns the current first item of the Deque
  // EFFECT: removes the current first item of the Deque
  T removeFromHead() {
    return this.header.removeFromHead();
  }

  // Returns the current last item of the Deque
  // EFFECT: removes the current last item of the Deque
  T removeFromTail() {
    return this.header.removeFromTail();
  }
}

// Represents a node
abstract class ANode<T> {
  ANode<T> next;
  ANode<T> prev;

  // EFFECT: Sets this node's next field to the given node
  void setNext(ANode<T> node) {
    this.next = node;
  }

  // EFFECT: Sets this ANode's prev field to the given node
  void setPrev(ANode<T> node) {
    this.prev = node;
  }

  // Find the number of nodes in this ANode
  abstract int sizeHelper();

  // Removes this ANode from its list
  abstract T removeThis();

  // Help remove the first node that is the same as this ANode
  abstract void removeNodeHelper(ANode<T> node);
}

// Represents a sentinel node
class Sentinel<T> extends ANode<T> {
  Sentinel() {
    this.next = this;
    this.prev = this;
  }

  // The size of this Sentinel is the size of what we are pointing to
  int size() {
    return this.next.sizeHelper();
  }

  // If we are pointing to this Sentinel, we want to stop
  int sizeHelper() {
    return 0;
  }

  // Consumes a value of type T and inserts it at the front of this Sentinel
  void addToHead(T t) {
    Node<T> node = new Node<T>(t, this.next, this);
  }

  // Consumes a value of type T and inserts it at the tail of this Sentinel
  void addToTail(T t) {
    Node<T> node = new Node<T>(t, this, this.prev);
  }

  // Removes the first node from this Sentinel
  T removeFromHead() {
    return this.next.removeThis();
  }

  // Removes the last node from this Sentinel
  T removeFromTail() {
    return this.prev.removeThis();
  }

  // Remove this Sentinel from the list
  T removeThis() {
    throw new RuntimeException("Cannot remove from an empty list");
  }

  // Removes the given node from this Sentinel
  void removeNode(ANode<T> node) {
    if (node == this) {
      return;
    } else {
      this.next.removeNodeHelper(node);
    }
  }

  // If the given node is the Sentinel the method does not need to return anything
  void removeNodeHelper(ANode<T> node) {
    return;
  }
}

// Represents a node containing data
class Node<T> extends ANode<T> {
  T data;

  Node(T data) {
    this.data = data;
    this.next = null;
    this.prev = null;
  }

  Node(T data, ANode<T> next, ANode<T> prev) {
    if (next == null || prev == null) {
      throw new IllegalArgumentException("The given nodes cannot be null");
    }
    this.data = data;
    this.next = next;
    this.prev = prev;
    // Update the given nodes to refer back to this node
    next.setPrev(this);
    prev.setNext(this);
  }

  // Find the number of nodes in this Node
  public int sizeHelper() {
    return 1 + this.next.sizeHelper();
  }

  // Remove this Node from the list
  public T removeThis() {
    this.next.setPrev(this.prev);
    this.prev.setNext(this.next);
    // Isolate this Node's links
    this.next = this;
    this.prev = this;
    return this.data;
  }

  // Help remove the given node in this Node
  public void removeNodeHelper(ANode<T> node) {
    if (this == node) {
      this.removeThis();
    } else {
      this.next.removeNodeHelper(node);
    }
  }
}

// Represents a mutable collection of items
interface ICollection<T> {
  // Is this collection empty?
  boolean isEmpty();

  // EFFECT: adds the item to the collection
  void add(T item);

  // Returns the first item of the collection
  // EFFECT: removes that first item
  T remove();
}

// Represents a stack
class Stack<T> implements ICollection<T> {
  private final Deque<T> contents;

  Stack() {
    this.contents = new Deque<T>();
  }

  public boolean isEmpty() {
    return this.contents.size() == 0;
  }

  public T remove() {
    return this.contents.removeFromHead();
  }

  public void add(T item) {
    this.contents.addToHead(item);
  }
}

// Represents a queue
class Queue<T> implements ICollection<T> {
  private final Deque<T> contents;

  Queue() {
    this.contents = new Deque<T>();
  }

  public boolean isEmpty() {
    return this.contents.size() == 0;
  }

  public T remove() {
    return this.contents.removeFromHead();
  }

  public void add(T item) {
    this.contents.addToTail(item);
  }
}

// Represents examples and tests for Mazes
class ExamplesMazes {
  Maze m;
  
  void init() {
    m = new Maze(3, 3, new ArrayList<>(List.of(-1, -2, -3, -6, 4, 2, 7, -5)));
  }
  
  // Testing render/maze construction
  void testRender(Tester t) {
    this.init();

    m.render(new ArrayList<>(), new ArrayList<>(), Optional.empty(),
            10, true, 8, null, 0).saveImage("m1.png");

    m.render(new ArrayList<>(List.of(1, 4, 5, 8, 7, 2, 3, 6, 9)),
            new ArrayList<>(List.of(1, 4, 5, 2, 3, 6, 9)),
            Optional.empty(), 10,
            true, 8, null, 0).saveImage("m2.png");
  }

  // Testing getCellPosition
  void testCellPos(Tester t) {
    this.init();
    t.checkExpect(m.getCellPosition(1), new Posn(1, 1));
    t.checkExpect(m.getCellPosition(5), new Posn(2, 2));
    t.checkExpect(m.getCellPosition(8), new Posn(2, 3));
  }

  // Testing getNeighbor
  void testNeighbor(Tester t) {
    this.init();
    t.checkExpect(m.getNeighbor(3, Direction.DOWN), Optional.of(6));
    t.checkExpect(m.getNeighbor(4, Direction.DOWN), Optional.empty());
    t.checkExpect(m.getNeighbor(4, Direction.RIGHT), Optional.of(5));
    t.checkExpect(m.getNeighbor(6, Direction.RIGHT), Optional.empty());
    t.checkExpect(m.getNeighbor(4, Direction.UP), Optional.of(1));
    t.checkExpect(m.getNeighbor(1, Direction.UP), Optional.empty());
    t.checkExpect(m.getNeighbor(8, Direction.LEFT), Optional.of(7));
    t.checkExpect(m.getNeighbor(9, Direction.LEFT), Optional.empty());
  }

  // Testing getNeighbors
  void testNeighbors(Tester t) {
    this.init();
    t.checkExpect(m.getNeighbors(4), new ArrayList<>(List.of(1, 5)));
    t.checkExpect(m.getNeighbors(3), new ArrayList<>(List.of(6, 2)));
    t.checkExpect(m.getNeighbors(5), new ArrayList<>(List.of(2, 8, 4)));
  }

  // Testing validMove
  void testValidMove(Tester t) {
    this.init();
    t.checkExpect(m.validMove(6, Direction.DOWN), true);
    t.checkExpect(m.validMove(3, Direction.LEFT), true);
    t.checkExpect(m.validMove(7, Direction.UP), false);
    t.checkExpect(m.validMove(1, Direction.RIGHT), false);
  }

  // Testing getEnd
  void testEnd(Tester t) {
    this.init();
    t.checkExpect(m.getEnd(), 9);
  }

  // Testing newMaze

  // Testing EdgeComparator


}