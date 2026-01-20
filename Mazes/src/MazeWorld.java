import java.awt.*;
import java.util.*;

import javalib.impworld.*;
import javalib.worldimages.*;
import tester.Tester;

// Represents a simplified world with a maze that can be solved using BFS or DFS
class MazeWorld extends World {
  // These fields are not marked as final for the purpose of resetting with a new maze world state
  private Maze maze;
  private MazeSearch search;
  private ArrayList<Integer> cellsVisited;
  private ArrayList<Integer> solutionPath;
  private int mazeConstructionStep;
  private boolean inConstructionMode;
  private ArrayList<Integer> dfsVisited;
  private ArrayList<Integer> bfsVisited;
  // These fields are modified in the functionality of displaying searches/toggling settings
  private int currentStep;
  private boolean searchComplete;
  private boolean useBfs;
  private Optional<Integer> playerPos;
  private boolean manual;
  private boolean showVisited;
  private final int cellSize;
  private double vertBias;
  private HashMap<Integer, Integer> distancesFromStart;
  private HashMap<Integer, Integer> distancesToEnd;
  private int colorMode; // 0 = normal, 1 = start distances, 2 = end distances

  // Constructs a MazeWorld with the given width, height, and cell size
  MazeWorld(int width, int height, int cellSize) {
    this.maze = new Maze(width, height);
    this.search = new MazeSearch(this.maze);
    this.cellsVisited = new ArrayList<>();
    this.solutionPath = this.search.bfs(1, this.maze.getEnd());
    this.bfsVisited = this.search.getVisitedCells();
    this.search.dfs(1, this.maze.getEnd());
    this.dfsVisited = this.search.getVisitedCells();
    this.searchComplete = false;
    this.useBfs = true;
    this.playerPos = Optional.empty();
    this.manual = true;
    this.showVisited = true;
    this.cellSize = cellSize;
    this.mazeConstructionStep = 0;
    this.inConstructionMode = true;
    this.vertBias = 0.5;
    this.distancesFromStart = new HashMap<>();
    this.distancesToEnd = new HashMap<>();
    this.colorMode = 0;
  }

  // Create a new random maze
  // EFFECT: Modifies the fields of this MazeWorld and sets them back to their "default"
  void newMaze() {
    this.maze = this.maze.newMaze(this.vertBias);
    this.search = new MazeSearch(this.maze);
    this.cellsVisited = new ArrayList<>();
    this.solutionPath = this.search.bfs(1, this.maze.getEnd());
    this.bfsVisited = this.search.getVisitedCells();
    this.search.dfs(1, this.maze.getEnd());
    this.dfsVisited = this.search.getVisitedCells();
    this.currentStep = 0;
    this.searchComplete = false;
    this.playerPos = Optional.empty();
    this.manual = true;
    this.mazeConstructionStep = 0;
    this.inConstructionMode = true; // Start construction when new maze is created
    this.distancesFromStart = new HashMap<>();
    this.distancesToEnd = new HashMap<>();
    this.colorMode = 0;
  }

  // Calculate the distances from start and to end for the current maze
  // EFFECT: performs the above calculations and stores them in their corresponding fields
  private void calculateDistances() {
    this.distancesFromStart = this.search.calculateDistances(1);
    this.distancesToEnd = this.search.calculateDistances(this.maze.getEnd());
  }

  // Move the player in the given direction if possible
  // EFFECT: Modifies this MazeWorlds current step, visited cells, player position, manual toggle,
  // search complete flag, construction mode state if necessary
  private void move(Direction d) {
    // Wrap in manual to prevent movement during algorithm searches
    if (this.manual) {
      if (this.playerPos.isEmpty()) {
        this.playerPos = Optional.of(1);
      }

      Optional<Integer> nextPos = this.maze.getNeighbor(this.playerPos.get(), d);

      if (nextPos.isPresent() && this.maze.validMove(this.playerPos.get(), d)) {
        this.currentStep += 1;
        this.cellsVisited.add(nextPos.get());

        this.playerPos = nextPos;
      }

      if (this.maze.getEnd() == playerPos.get()) {
        this.searchComplete = true;
        this.playerPos = Optional.empty();
      }
    }
  }

  // Handle key events
  // EFFECT: activates the effect of the pressed key (if any)
  public void onKeyEvent(String key) {
    // Stop construction mode when any key is pressed
    this.inConstructionMode = false;

    switch (key) {
      case "n": // Generate a new maze
        this.newMaze();
        break;
      case "v": // Toggle viewing visited paths
        this.showVisited = !this.showVisited;
        break;
      case "b": // Toggle between BFS and DFS
        this.useBfs = !this.useBfs;
        break;
      case "r": // Reset the current maze
        this.cellsVisited = new ArrayList<>();
        this.currentStep = 0;
        this.searchComplete = false;
        this.playerPos = Optional.empty();
        this.manual = true;
        break;
      case "s": // Search
        if (this.useBfs) {
          this.cellsVisited = this.bfsVisited;
        } else {
          this.cellsVisited = this.dfsVisited;
        }
        this.manual = false;
        this.currentStep = 0;
        this.searchComplete = false;
        this.playerPos = Optional.empty();
        break;
      case "c": // Cycle color mode
        this.colorMode = (this.colorMode + 1) % 3;
        if (this.colorMode > 0 && this.distancesFromStart.isEmpty()) {
          calculateDistances();
        }
        break;
        
      case "left":
        this.move(Direction.LEFT);
        break;
      case "right":
        this.move(Direction.RIGHT);
        break;
      case "up":
        this.move(Direction.UP);
        break;
      case "down":
        this.move(Direction.DOWN);
        
        break;
      case "1":
        this.vertBias = 0.0;
        break;
      case "2":
        this.vertBias = 0.25;
        break;
      case "3":
        this.vertBias = 0.5;
        break;
      case "4":
        this.vertBias = 0.75;
        break;
      case "5":
        this.vertBias = 1.0;
        break;
        
      default:
        break; // Do nothing for other keys
    }
  }

  // Handle world ticks
  // EFFECT: Performs a step in maze construction or algorithm traversal, if applicable
  public void onTick() {
    if (this.inConstructionMode) {
      // If we're still constructing the maze, remove one wall per tick
      if (this.mazeConstructionStep < this.maze.getPathCount()) {
        this.mazeConstructionStep += 1;
      } else {
        // Construction animation is complete
        this.inConstructionMode = false;
      }
    } else if ((this.manual && this.cellsVisited.contains(this.maze.getEnd()))
            || (!this.manual && !this.cellsVisited.isEmpty()
            && this.cellsVisited.get(this.currentStep) == this.maze.getEnd())) {
      // This marks the search as complete in two different scenarios:
      // 1. In manual mode: if the player has visited the end cell at any point
      // 2. In automatic mode: if the current step in the animation has reached the end cell
      this.searchComplete = true;
    } else if (!this.manual) {
      // Only increment step counter in automatic mode
      // This advances the animation of the path finding algorithm
      this.currentStep += 1;
    }
  }

  // Render the current world state
  public WorldScene makeScene() {
    ArrayList<Integer> visibleCells = new ArrayList<>();
    ArrayList<Integer> pathCells = new ArrayList<>();

    // Show visited
    for (int i = 0; i < Math.min(this.currentStep, this.cellsVisited.size()); i += 1) {
      visibleCells.add(this.cellsVisited.get(i));
    }

    // Show solution
    if (this.searchComplete) {
      pathCells.addAll(this.solutionPath);
    }

    // How many edges should we currently be rendering?
    int edgesShown = this.inConstructionMode ? this.mazeConstructionStep : this.maze.getPathCount();

    // Get distances map based on the current color mode
    HashMap<Integer, Integer> distances = null;
    if (this.colorMode == 1) {
      distances = this.distancesFromStart;
    } else if (this.colorMode == 2) {
      distances = this.distancesToEnd;
    }

    WorldImage mazeImage = this.maze.render(visibleCells, pathCells,
            this.playerPos, this.cellSize, this.showVisited, edgesShown, distances, this.colorMode);

    int mazeWidth = (int) mazeImage.getWidth();
    int mazeHeight = (int) mazeImage.getHeight();

    // Place maze
    WorldScene scene = new WorldScene(mazeWidth, mazeHeight);
    scene.placeImageXY(mazeImage, mazeWidth / 2, mazeHeight / 2);

    // Check if maze width is wide enough to support the HUD
    // Note that a more responsive design would be better but this is for simplicity
    if (mazeWidth / this.cellSize > 13) {
      // Place HUD at the top of the maze
      scene.placeImageXY(this.makeHUD(), mazeWidth / 2, 10);
    }
    
    return scene;
  }
  
  // Makes a HUD with information about the maze
  private WorldImage makeHUD() {
    // Wrong moves (cells visited that aren't in the solution path)
    int bfsWrongMoves = this.bfsVisited.size() - this.solutionPath.size();
    int dfsWrongMoves = this.dfsVisited.size() - this.solutionPath.size();

    // Is bfs or dfs faster?
    String fasterAlgo = "Faster: " + (this.bfsVisited.size() <= this.dfsVisited.size()
            ? "BFS" : "DFS");

    // Wrong move info
    String wrongMovesInfo = "";
    if (!this.manual) {
      if (this.useBfs) {
        wrongMovesInfo = " | BFS wrong moves: " + bfsWrongMoves;
      } else {
        wrongMovesInfo = " | DFS wrong moves: " + dfsWrongMoves;
      }
    }

    // Current search mode (Manual, BFS, or DFS)
    String currentSearch = "Mode: " + (this.manual ? "Manual" : (this.useBfs ? "BFS" : "DFS"));
    // Current selected bias percentage (0%, 25%, 50%, 75%, 100%)
    int biasPercent = (int) (this.vertBias * 100);
    String biasText = "Bias: " + biasPercent + "% vertical";

    TextImage infoText = new TextImage(
            fasterAlgo + wrongMovesInfo + " | " + currentSearch + " | " + biasText,
            12, Color.BLACK);

    // Add a background to make the HUD text stand out against the maze
    RectangleImage textBackground = new RectangleImage(
            (int) infoText.getWidth() + 10, 20,
            OutlineMode.SOLID, new Color(255, 255, 255, 200));
    
    return new OverlayImage(infoText, textBackground);
  }
}

// Represents examples and tests for MazeWorld
class ExamplesMazeWorld {
  // @TODO: add tests

  // Testing constructor

  // Testing newMaze

  // Testing move

  // Testing onKeyEvent

  // Testing onTick

  // Testing makeScene

  void testMazeWorld(Tester t) {
    final int CELL_SIZE = 30;
    final int WIDTH = 14;
    final int HEIGHT = 14;

    MazeWorld world = new MazeWorld(WIDTH, HEIGHT, CELL_SIZE);
    world.bigBang(WIDTH * CELL_SIZE,
            HEIGHT * CELL_SIZE,
            0.01);
  }
}
