import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class Maze extends JPanel {

    static final int CELL_SIZE = 40;  // pixel size of each cell

    // Maze size
    int N;

    // Each cell belongs to a Set. When two cells are joined, their sets merge.
    List<Set<Integer>> sets;
    Map<Integer, Set<Integer>> cellToSet;  // tells us which set each cell is in using integer cell IDs

    int[][] walls;     // each wall = {r1, c1, r2, c2} (two adjacent cells)
    boolean[] removed; // whether each wall has been removed
    int wallIndex = 0; // which wall we are processing next
    boolean done = false;
    List<int[]> path = null;  // cell coords [row,col] from start to end, set when done

    int startRow, startCol;
    int endRow,   endCol;


    // Constructor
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
        if (startSide.equals("top")) {
            endSide = "bottom";
        } else {
            endSide = "right";
        }

        // randomCellOnSide returns [row, col]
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

        // Convert wallList to array for easier indexing
        walls = new int[wallList.size()][];
        for (int i = 0; i < wallList.size(); i++) {
            walls[i] = wallList.get(i);
        }
        removed = new boolean[walls.length];
    }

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

    // Returns a random cell [row, col] along the given side of the maze
    int[] randomCellOnSide(String side) {
        int i = new Random().nextInt(1, N - 1);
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

    // Called once per timer tick — processes one wall and checks if we're done
    void step() {
        if (done || wallIndex >= walls.length) {
            return;
        }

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


    // BFS from start to end using only removed walls as edges; returns ordered cell list
    List<int[]> findPath() {
        Map<Integer, Integer> parent = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>();
        int startID = cellID(startRow, startCol);
        int endID   = cellID(endRow, endCol);
        parent.put(startID, -1);
        queue.add(startID);

        // Build adjacency from removed walls
        Map<Integer, List<Integer>> adj = new HashMap<>();
        for (int i = 0; i < walls.length; i++) {
            if (!removed[i]) continue;
            int a = cellID(walls[i][0], walls[i][1]);
            int b = cellID(walls[i][2], walls[i][3]);
            adj.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
            adj.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
        }

        while (!queue.isEmpty()) {
            int cur = queue.poll();
            if (cur == endID) break;
            for (int nb : adj.getOrDefault(cur, Collections.emptyList())) {
                if (!parent.containsKey(nb)) {
                    parent.put(nb, cur);
                    queue.add(nb);
                }
            }
        }

        // Reconstruct path from end back to start
        List<int[]> result = new ArrayList<>();
        for (int id = endID; id != -1; id = parent.get(id)) {
            result.add(new int[]{id / N, id % N});
        }
        Collections.reverse(result);
        return result;
    }

    // java.awt processes to display the maze
    // taken from documentation for JPanel: https://docs.oracle.com/javase/tutorial/uiswing/painting/index.html
    // Java Swing calls paintComponent every time the window needs to be redrawn,
    // e.g. when the timer calls repaint() after processing each wall in step()
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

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

        // Draw the outer border with gaps at start and end
        Graphics2D g2 = (Graphics2D) g;
        g2.setStroke(new BasicStroke(3));
        g.setColor(Color.BLACK);

        // Top edge
        if (startRow == 0)
            drawEdgeWithGap(g, "top", startCol, N);
        else if (endRow == 0)
            drawEdgeWithGap(g, "top", endCol, N);
        else
            g.drawLine(0, 0, N * CELL_SIZE, 0);

        // Bottom edge
        if (startRow == N - 1)
            drawEdgeWithGap(g, "bottom", startCol, N);
        else if (endRow == N - 1)
            drawEdgeWithGap(g, "bottom", endCol, N);
        else
            g.drawLine(0, N * CELL_SIZE, N * CELL_SIZE, N * CELL_SIZE);

        // Left edge
        if (startCol == 0)
            drawEdgeWithGap(g, "left", startRow, N);
        else if (endCol == 0)
            drawEdgeWithGap(g, "left", endRow, N);
        else
            g.drawLine(0, 0, 0, N * CELL_SIZE);

        // Right edge
        if (startCol == N - 1)
            drawEdgeWithGap(g, "right", startRow, N);
        else if (endCol == N - 1)
            drawEdgeWithGap(g, "right", endRow, N);
        else
            g.drawLine(N * CELL_SIZE, 0, N * CELL_SIZE, N * CELL_SIZE);

        // Draw the solution path as a red line through cell centers
        if (done && path != null && path.size() > 1) {
            g2.setColor(Color.RED);
            g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int half = CELL_SIZE / 2;
            for (int i = 0; i < path.size() - 1; i++) {
                int x1 = path.get(i)[1]     * CELL_SIZE + half;
                int y1 = path.get(i)[0]     * CELL_SIZE + half;
                int x2 = path.get(i + 1)[1] * CELL_SIZE + half;
                int y2 = path.get(i + 1)[0] * CELL_SIZE + half;
                g2.drawLine(x1, y1, x2, y2);
            }
        }
    }


    // Draws one border edge with a one-cell gap at position gapIndex
    void drawEdgeWithGap(Graphics g, String side, int gapIndex, int n) {
        int gap1 = gapIndex * CELL_SIZE;
        int gap2 = (gapIndex + 1) * CELL_SIZE;
        int end  = n * CELL_SIZE;
        switch (side) {
            case "top":
                g.drawLine(0, 0, gap1, 0);
                g.drawLine(gap2, 0, end, 0);
                break;
            case "bottom":
                g.drawLine(0, end, gap1, end);
                g.drawLine(gap2, end, end, end);
                break;
            case "left":
                g.drawLine(0, 0, 0, gap1);
                g.drawLine(0, gap2, 0, end);
                break;
            case "right":
                g.drawLine(end, 0, end, gap1);
                g.drawLine(end, gap2, end, end);
                break;
        }
    }

    // Panel displayed to the right of the maze showing all current disjoint sets as bracketed ID lists
    static class SetPanel extends JPanel {
        static final int WIDTH     = 220;
        static final int FONT_SIZE = 13;
        static final int LINE_GAP  = 6;  // extra vertical gap between sets

        Maze maze;

        SetPanel(Maze maze) {
            this.maze = maze;
            setBackground(Color.WHITE);
        }

        @Override
        public Dimension getPreferredSize() {
            // Compute exact height needed by running the draw logic dry
            return new Dimension(WIDTH, computeHeight());
        }

        // Walks through the same layout logic as paintComponent but only tallies height
        private int computeHeight() {
            // Use a dummy graphics to get font metrics
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_RGB);
            Graphics g = img.getGraphics();
            g.setFont(new Font("Monospaced", Font.PLAIN, FONT_SIZE));
            FontMetrics fm = g.getFontMetrics();
            g.dispose();

            int lineH = fm.getHeight();
            int y = 36; // below header
            List<Set<Integer>> sorted = sortedSets();
            for (Set<Integer> s : sorted) {
                y = measureSet(fm, s, y, WIDTH - 16, lineH);
                y += LINE_GAP;
            }
            return Math.max(maze.N * CELL_SIZE, y + 8);
        }

        // Returns sets sorted by their minimum element for a stable display order
        private List<Set<Integer>> sortedSets() {
            List<Set<Integer>> sorted = new ArrayList<>(maze.sets);
            sorted.sort((a, b) -> Collections.min(a) - Collections.min(b));
            return sorted;
        }

        // Simulates drawing a set and returns the y position after the last line.
        // When g is non-null it also draws; when null it only measures.
        private int measureSet(FontMetrics fm, Set<Integer> s, int startY, int maxW, int lineH) {
            return drawOrMeasureSet(null, fm, s, 8, startY, maxW, lineH);
        }

        private int drawOrMeasureSet(Graphics g, FontMetrics fm, Set<Integer> s, int x, int startY, int maxW, int lineH) {
            List<Integer> ids = new ArrayList<>(s);
            Collections.sort(ids);

            int y = startY + lineH;  // drawString baseline
            StringBuilder cur = new StringBuilder("[ ");

            for (int i = 0; i < ids.size(); i++) {
                // Token is the ID plus a trailing space separator (except before the closing bracket)
                String token = ids.get(i) + (i < ids.size() - 1 ? " " : "");
                String withClose = cur + token + " ]";

                // Wrap before adding this token if it would overflow
                if (fm.stringWidth(withClose) > maxW && cur.length() > 2) {
                    if (g != null) g.drawString(cur.toString(), x, y);
                    y += lineH;
                    cur = new StringBuilder("  "); // indent continuation lines
                }
                cur.append(token);
            }

            cur.append(" ]");
            if (g != null) g.drawString(cur.toString(), x, y);
            return y; // return baseline y of the last line drawn
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            g.setColor(Color.WHITE);
            g.fillRect(0, 0, getWidth(), getHeight());

            // Header
            g.setColor(Color.BLACK);
            g.setFont(new Font("Arial", Font.BOLD, 13));
            g.drawString("Disjoint Sets (" + maze.sets.size() + ")", 8, 20);

            Font mono = new Font("Monospaced", Font.PLAIN, FONT_SIZE);
            g.setFont(mono);
            FontMetrics fm = g.getFontMetrics();
            int lineH  = fm.getHeight();
            int maxW   = getWidth() - 16;

            int y = 36;
            for (Set<Integer> s : sortedSets()) {
                int endY = drawOrMeasureSet(g, fm, s, 8, y, maxW, lineH);
                y = endY + LINE_GAP;
            }
        }
    }

    public static void main(String[] args) {
        String input = JOptionPane.showInputDialog("Enter maze size N:");
        int N = Integer.parseInt(input);
        if (N < 3) {
            JOptionPane.showMessageDialog(null, "Please enter an integer N >= 3.");
            return;
        }

        Maze maze = new Maze(N);
        maze.setPreferredSize(new Dimension(N * CELL_SIZE, N * CELL_SIZE));

        SetPanel setPanel = new SetPanel(maze);
        JScrollPane scrollPane = new JScrollPane(setPanel);
        scrollPane.setPreferredSize(new Dimension(SetPanel.WIDTH + 20, N * CELL_SIZE));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBorder(null);

        JLabel statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 18));
        statusLabel.setForeground(Color.BLUE);
        statusLabel.setHorizontalAlignment(JLabel.CENTER);

        JButton solveBtn = new JButton("Solve");
        solveBtn.setEnabled(false);
        solveBtn.addActionListener(e -> {
            maze.path = maze.findPath();
            maze.repaint();
        });

        JPanel north = new JPanel();
        north.add(statusLabel);

        JPanel south = new JPanel();
        south.add(solveBtn);

        JFrame frame = new JFrame("Maze Generator");
        frame.add(north, java.awt.BorderLayout.NORTH);
        frame.add(maze, java.awt.BorderLayout.CENTER);
        frame.add(scrollPane, java.awt.BorderLayout.EAST);
        frame.add(south, java.awt.BorderLayout.SOUTH);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        // Timer fires every 30ms — each tick processes one wall
        Timer timer = new Timer(30, null);
        timer.addActionListener(e -> {
            maze.step();
            maze.repaint();
            setPanel.revalidate();
            setPanel.repaint();
            if (maze.done) {
                timer.stop();
                solveBtn.setEnabled(true);
                statusLabel.setText("Path Found!");
            }
        });
        timer.start();
    }
}
