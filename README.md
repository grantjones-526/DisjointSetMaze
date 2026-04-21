# DisjointSetMaze
This project creates an N by N maze using a disjoint set data structure.

Each cell starts as its own set. Walls between cells are shuffled and processed one at a time — if the two cells on either side belong to different sets, the wall is removed and the sets are merged. This continues until the start and end cells land in the same set, guaranteeing exactly one path between them.

The animated display shows the maze being built on the left and all current disjoint sets on the right. Each set is listed as a bracketed group of cell IDs (e.g. `[ 0 3 6 ]`). As walls are removed and sets combine, the brackets grow in real time. Once the maze is complete, press **Solve** to trace the path from entrance to exit.