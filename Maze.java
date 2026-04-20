package DisjointSetMaze;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class Maze extends JPanel {

    // ─── SETTINGS ─────────────────────────────────────────────────────────────
    static final int CELL_SIZE = 40;  // pixel size of each cell

    // ─── MAZE STATE ───────────────────────────────────────────────────────────
    int N;

    // Each cell belongs to a Set. When two cells are joined, their sets merge.
    List<Set<Integer>> sets;          // all current disjoint sets
    Map<Integer, Set<Integer>> cellToSet;  // tells us which set each cell is in

    int[][] walls;     // each wall = {r1, c1, r2, c2} (two adjacent cells)
    boolean[] removed; // whether each wall has been removed
    int wallIndex = 0; // which wall we are processing next
    boolean done = false;

    int startRow, startCol;
    int endRow,   endCol;


    // ─── CONSTRUCTOR ──────────────────────────────────────────────────────────
    Maze(int n) {
        this.N = n;

        // Each cell starts as its own set containing just itself
        sets = new ArrayList<>();
        // cellToSet allows us to find the set of any cell with key = cell ID
        cellToSet = new HashMap<>();

        /*
        For a 3x3 maze, we have 9 cells with IDs:
            {0}, {1}, {2}, 
            {3}, {4}, {5}, 
            {6}, {7}, {8}
        Each cell is its own set created by the for loop below.
        */

        // Creates sets and adds cell ID
        for (int i = 0; i < N * N; i++) {
            Set<Integer> s = new HashSet<>();
            s.add(i);
            sets.add(s);
            cellToSet.put(i, s);
        }

        // start with a random side
        String[] sides = {"top", "left"};
        String startSide = sides[new Random().nextInt(2)];
        String endSide;

        // end is on the opposite side from start
        if (startSide == "top") {
            endSide = "bottom";
        } else {
            endSide = "right";
        }

        // random cell on side returns [row, col]
        int[] start = randomCellOnSide(startSide);
        int[] end   = randomCellOnSide(endSide);
        startRow = start[0];  
        startCol = start[1];
        endRow   = end[0];    
        endCol   = end[1];

        // wallList contains all groups of adjacent cells, i.e. all walls that could potentially be removed
        List<int[]> wallList = new ArrayList<>();
        // {r1, c1, r2, c2} represents a wall between (r1, c1) and (r2, c2)
        // i.e. a wall between two adjacent cells in the same row or same column (0, 0, 0, 1) is a wall between (0, 0) and (0, 1)
        // (1, 2, 2, 2) is a wall between (1, 2) and (2, 2)
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                if (c + 1 < N) wallList.add(new int[]{r, c, r, c + 1}); // wall to the right
                if (r + 1 < N) wallList.add(new int[]{r, c, r + 1, c}); // wall below
            }
        }

        // Shuffle so walls are processed in random order — this ensures a random maze each time
        Collections.shuffle(wallList);
        walls   = wallList.toArray(new int[0][]);
        removed = new boolean[walls.length];
    }


    // ─── DISJOINT SET OPERATIONS ──────────────────────────────────────────────

    // Merge the sets of cells a and b. Returns true if they were in different sets.
    boolean union(int a, int b) {
        // finds set a and b by looking up the cell ID in cellToSet
        Set<Integer> setA = cellToSet.get(a);
        Set<Integer> setB = cellToSet.get(b);

        if (setA == setB){
            return false;  // already in the same set, do nothing
        } 

        // Pour every cell from setB into setA
        for (int cell : setB) {
            setA.add(cell);
            cellToSet.put(cell, setA);  // each moved cell now points to setA (it gets setA ID instead of setB ID)
        }

        sets.remove(setB);  // setB no longer exists
        return true;
    }

    // Returns true if cells a and b are in the same set (i.e. connected)
    boolean connected(int a, int b) {
        return cellToSet.get(a) == cellToSet.get(b);
    }


    // ─── HELPER ───────────────────────────────────────────────────────────────

    // Returns a random cell [row, col] along the given side of the maze
    int[] randomCellOnSide(String side) {
        int i = new Random().nextInt(N);
        // returns a coordinate on the given side with row or column = i
        switch (side) {
            case "top":    
                return new int[]{0, i};
            case "bottom": 
                return new int[]{N - 1, i};
            case "left":   
                return new int[]{i, 0};
            default:       
                return new int[]{i, N - 1}; // right
        }
    }

    // Convert (row, col) to a single cell ID
    int cellID(int row, int col) {
        return row * N + col;
    }


    // ─── ANIMATION STEP ───────────────────────────────────────────────────────

    // Called once per timer tick — processes one wall and checks if we're done
    void step() {
        if (done || wallIndex >= walls.length) return;

        int[] wall = walls[wallIndex];
        int r1 = wall[0], c1 = wall[1];
        int r2 = wall[2], c2 = wall[3];

        // Only remove the wall if the two cells are in different sets
        // If the cells have 2 different set IDs, we need to merge the sets and update cellToSet for each cell in the merged set
        if (union(cellID(r1, c1), cellID(r2, c2))) {
            removed[wallIndex] = true;
        }

        wallIndex++;

        // A path exists once start and end land in the same set
        if (connected(cellID(startRow, startCol), cellID(endRow, endCol))) {
            done = true;
        }
    }


    // ─── DRAWING ──────────────────────────────────────────────────────────────

    // java.awt processes to display the maze
    // taken from documentation for JPanel: https://docs.oracle.com/javase/tutorial/uiswing/painting/index.html
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // Draw start cell (green) and end cell (red)
        g.setColor(Color.GREEN);
        g.fillRect(startCol * CELL_SIZE + 2, startRow * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4);

        g.setColor(Color.RED);
        g.fillRect(endCol * CELL_SIZE + 2, endRow * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4);

        // Draw each wall that has not been removed
        g.setColor(Color.BLACK);
        for (int i = 0; i < walls.length; i++) {
            if (removed[i]) continue;

            int r1 = walls[i][0], c1 = walls[i][1];
            int r2 = walls[i][2], c2 = walls[i][3];

            if (r1 == r2) {
                // Vertical wall between two cells in the same row
                int x = Math.max(c1, c2) * CELL_SIZE;
                g.drawLine(x, r1 * CELL_SIZE, x, r1 * CELL_SIZE + CELL_SIZE);
            } else {
                // Horizontal wall between two cells in the same column
                int y = Math.max(r1, r2) * CELL_SIZE;
                g.drawLine(c1 * CELL_SIZE, y, c1 * CELL_SIZE + CELL_SIZE, y);
            }
        }

        // Draw the outer border
        Graphics2D g2 = (Graphics2D) g;
        g2.setStroke(new BasicStroke(3));
        g.drawRect(0, 0, N * CELL_SIZE, N * CELL_SIZE);

        // Show message when a path has been found
        if (done) {
            g.setColor(new Color(255, 255, 255, 200));
            g.fillRect(N * CELL_SIZE / 4, N * CELL_SIZE / 2 - 20, N * CELL_SIZE / 2, 40);
            g.setColor(Color.BLUE);
            g.setFont(new Font("Arial", Font.BOLD, 24));
            g.drawString("Path Found!", N * CELL_SIZE / 2 - 60, N * CELL_SIZE / 2 + 8);
        }
    }


    // ─── MAIN ─────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        String input = JOptionPane.showInputDialog("Enter maze size N:");
        int N = Integer.parseInt(input);

        Maze maze = new Maze(N);
        maze.setPreferredSize(new Dimension(N * CELL_SIZE, N * CELL_SIZE));

        JFrame frame = new JFrame("Maze Generator");
        frame.add(maze);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        // Timer fires every 30ms — each tick processes one wall
        Timer timer = new Timer(30, e -> {
            maze.step();
            maze.repaint();
        });
        timer.start();
    }
}
