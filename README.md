# JVector Connectivity Issue - Minimal Reproduction

This is a minimal reproducible example for [JVector issue #566](https://github.com/datastax/jvector/issues/566).

## Problem Description

When building an HNSW graph incrementally using `addGraphNode()`, only node 0 gets connections. All other nodes (999 out of 1000) have 0 connections.

**Expected behavior:** All nodes should have approximately M=16 connections per node in the HNSW graph.

**Actual behavior:** 
- Node 0: 16 connections ✓
- Nodes 1-999: 0 connections ✗

## Requirements

- Java 11 or higher
- Maven 3.6+

## How to Run

1. **Compile:**
   ```bash
   mvn clean compile
   ```

2. **Run:**
   ```bash
   mvn exec:java
   ```

## Expected Output

```
=== JVector Connectivity Issue - Minimal Reproduction ===

Generating 1000 random vectors...
✓ Generated 1000 vectors

Creating GraphIndexBuilder with parameters:
  M=16, efConstruction=100, neighborOverflow=1.2, alpha=1.2

Adding nodes incrementally using addGraphNode()...
  Added 100 nodes
  Added 200 nodes
  ...
  Added 1000 nodes
✓ All nodes added to graph

=== CONNECTIVITY ANALYSIS ===

Detailed connectivity for first 10 nodes:
  Node 0: 16 connections
  Node 1: 0 connections
  Node 2: 0 connections
  Node 3: 0 connections
  Node 4: 0 connections
  Node 5: 0 connections
  Node 6: 0 connections
  Node 7: 0 connections
  Node 8: 0 connections
  Node 9: 0 connections

=== SUMMARY ===
Total nodes: 1000
Nodes with connections: 1
Nodes with ZERO connections: 999
Average connections per node: 0.02

EXPECTED: ~16 connections per node
ACTUAL: Only node 0 has connections, rest have 0
```

## Key Details

- **JVector version:** 4.0.0-rc.5
- **Vector dimension:** 128
- **Number of vectors:** 1000
- **Graph parameters:** M=16, efConstruction=100
- **Build approach:** Incremental using `addGraphNode()` (not `build()`)

## Code Structure

The example follows this sequence:
1. Generate 1000 random 128-dimensional vectors
2. Create `ListRandomAccessVectorValues` wrapper
3. Create `BuildScoreProvider` with EUCLIDEAN similarity
4. Create `GraphIndexBuilder` with standard HNSW parameters
5. Get graph from builder using `getGraph()` (don't call `build()`)
6. Add all nodes incrementally using `addGraphNode(i, vector)`
7. Analyze connectivity - shows only node 0 has connections

## Notes

- This is a pure JVector reproduction with no external dependencies
- Uses the same incremental build approach shown in JVector examples
- The connectivity issue suggests the HNSW graph structure is not being properly built during incremental additions
