import java.util.*;
import tester.*;

// Represents a maze search algorithm
class MazeSearch {
  private final Maze maze;
  // Cells visited during the last search (not final for reset (ie new search with same maze))
  private ArrayList<Integer> visited;

  // Constructs a MazeSearch with the given Maze
  MazeSearch(Maze maze) {
    this.maze = maze;
    this.visited = new ArrayList<>();
  }

  // Breadth first search from start to end, returning the solution path
  ArrayList<Integer> bfs(int start, int end) {
    return searchHelp(start, end, new Queue<Integer>());
  }

  // Depth first search from start to end, returning the solution path
  ArrayList<Integer> dfs(int start, int end) {
    return searchHelp(start, end, new Stack<Integer>());
  }

  // Helper method for both BFS and DFS
  private ArrayList<Integer> searchHelp(int from, int to, ICollection<Integer> worklist) {
    ArrayList<Integer> alreadySeen = new ArrayList<>();
    // Reset last visited
    this.visited = new ArrayList<>();

    // Track which cell led to which cell for reconstruction
    HashMap<Integer, Integer> cameFrom = new HashMap<>();

    // Initialize the worklist with the starting cell
    worklist.add(from);

    // As long as the worklist isn't empty...
    while (!worklist.isEmpty()) {
      int next = worklist.remove();

      if (next == to) {
        // Success! Reconstruct and return the path
        this.visited.add(next);
        return reconstructPath(cameFrom, from, to);
      } else if (alreadySeen.contains(next)) {
        // Do nothing: we've already seen this one
      } else {
        // Add next to alreadySeen, since we're processing it
        alreadySeen.add(next);
        // Add to visited
        this.visited.add(next);

        // Add all the neighbors of next to the worklist for further processing
        ArrayList<Integer> neighbors = maze.getNeighbors(next);

        for (int neighbor : neighbors) {
          if (!alreadySeen.contains(neighbor)) {
            worklist.add(neighbor);
            // Remember how we got to this neighbor
            cameFrom.put(neighbor, next);
          }
        }
      }
    }
    // No path found
    return new ArrayList<>();
  }

  // Reconstructs the path from start to end using the given map
  private ArrayList<Integer> reconstructPath(HashMap<Integer, Integer> cameFrom,
                                             int start, int end) {
    ArrayList<Integer> path = new ArrayList<>();
    int current = end;

    // Work backwards from the end to the start
    while (current != start && cameFrom.containsKey(current)) {
      path.add(0, current);
      current = cameFrom.get(current);
    }

    // Add the start cell
    path.add(0, start);
    return path;
  }

  // Returns a list of all cells visited during the last search
  ArrayList<Integer> getVisitedCells() {
    return this.visited;
  }

  // Calculates the shortest distance to each reachable cell from startCell
  HashMap<Integer, Integer> calculateDistances(int startCell) {
    HashMap<Integer, Integer> distances = new HashMap<>();
    Queue<Integer> queue = new Queue<>();
    HashSet<Integer> visited = new HashSet<>();

    // Initialize with start cell
    queue.add(startCell);
    distances.put(startCell, 0);
    visited.add(startCell);

    while (!queue.isEmpty()) {
      int current = queue.remove();
      int currentDist = distances.get(current);

      // Add unvisited neighbors to the queue
      for (int neighbor : maze.getNeighbors(current)) {
        if (!visited.contains(neighbor)) {
          distances.put(neighbor, currentDist + 1);
          visited.add(neighbor);
          queue.add(neighbor);
        }
      }
    }

    return distances;
  }
}

// Represents examples and tests for MazeSearch
class ExamplesMazeSearch {
  Maze m;
  MazeSearch s;
  
  void init() {
    this.m = new Maze(3, 3, new ArrayList<>(List.of(-1, -4, -2, -5, -3, -6, 7, 8)));
    this.s = new MazeSearch(m);
  }

  // Testing BFS reaches inner cells
  void testBFS(Tester t) {
    this.init();
    s.bfs(1, 9);
    ArrayList<Integer> cells = s.getVisitedCells();
    t.checkExpect(cells.contains(5), true);
  }

  // Testing DFS doesn't go down all paths
  void testDFS(Tester t) {
    this.init();
    s.dfs(1, 9);
    ArrayList<Integer> cells = s.getVisitedCells();
    t.checkExpect(cells.contains(5), false);
  }

  // Testing solution find
  void testGetSolution(Tester t) {
    Maze maze = new Maze(3, 3, new ArrayList<>(List.of(-1, -2, -3, -6, 4, 2, 7, -5)));
    MazeSearch search = new MazeSearch(maze);
    ArrayList<Integer> path = search.bfs(1, 9);
    t.checkExpect(path, new ArrayList<>(Arrays.asList(1, 4, 5, 2, 3, 6, 9)));
  }
  
  // Testing calculateDistances
  void testDist(Tester t) {
    this.init();
    HashMap<Integer, Integer> dists = s.calculateDistances(1);
    t.checkExpect(dists.get(1), 0);
    t.checkExpect(dists.get(3), 6);
    t.checkExpect(dists.get(9), 4);
  }
}
