import io.github.jbellis.jvector.graph.GraphIndexBuilder;
import io.github.jbellis.jvector.graph.ListRandomAccessVectorValues;
import io.github.jbellis.jvector.graph.OnHeapGraphIndex;
import io.github.jbellis.jvector.graph.RandomAccessVectorValues;
import io.github.jbellis.jvector.graph.similarity.BuildScoreProvider;
import io.github.jbellis.jvector.vector.VectorSimilarityFunction;
import io.github.jbellis.jvector.vector.VectorizationProvider;
import io.github.jbellis.jvector.vector.types.VectorTypeSupport;
import io.github.jbellis.jvector.vector.types.VectorFloat;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal reproducible example for JVector issue #566
 * <p>
 * PROBLEM: When building graph incrementally using addGraphNode(),
 * only node 0 gets connections. All other nodes have 0 connections.
 * <p>
 * EXPECTED: All nodes should have connections (typically M=16 per node)
 * ACTUAL: 999/1000 nodes have 0 connections
 */
public class JVectorConnectivityIssue {
    
    private static final VectorTypeSupport VECTOR_TYPE_SUPPORT = 
            VectorizationProvider.getInstance().getVectorTypeSupport();
    private static final int DIMENSION = 128;
    private static final int NUM_VECTORS = 1000;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== JVector Connectivity Issue - Minimal Reproduction ===\n");
        
        // Step 1: Generate random vectors
        System.out.println("Generating " + NUM_VECTORS + " random vectors...");
        List<VectorFloat<?>> vectorList = new ArrayList<>();
        for (int i = 0; i < NUM_VECTORS; i++) {
            VectorFloat<?> vector = VECTOR_TYPE_SUPPORT.createFloatVector(DIMENSION);
            for (int j = 0; j < DIMENSION; j++) {
                vector.set(j, (float) Math.random());
            }
            vectorList.add(vector);
        }
        System.out.println("✓ Generated " + vectorList.size() + " vectors\n");
        
        // Step 2: Create RandomAccessVectorValues
        RandomAccessVectorValues ravv = new ListRandomAccessVectorValues(vectorList, DIMENSION);
        
        // Step 3: Create BuildScoreProvider
        BuildScoreProvider bsp = BuildScoreProvider.randomAccessScoreProvider(
                ravv,
                VectorSimilarityFunction.EUCLIDEAN
        );
        
        // Step 4: Create GraphIndexBuilder
        System.out.println("Creating GraphIndexBuilder with parameters:");
        System.out.println("  M=16, efConstruction=100, neighborOverflow=1.2, alpha=1.2");
        GraphIndexBuilder builder = new GraphIndexBuilder(
                bsp,
                DIMENSION,
                16,             // M
                100,            // efConstruction
                1.2f,           // neighborOverflow
                1.2f,           // alpha
                false,          // single layer
                true            // refineFinalGraph
        );
        
        // Step 5: Get graph directly (don't call build!)
        OnHeapGraphIndex index = (OnHeapGraphIndex) builder.getGraph();
        
        // Step 6: Add all nodes incrementally using addGraphNode()
        System.out.println("\nAdding nodes incrementally using addGraphNode()...");
        for (int i = 0; i < vectorList.size(); i++) {
            builder.addGraphNode(i, vectorList.get(i));
            
            if ((i + 1) % 100 == 0) {
                System.out.println("  Added " + (i + 1) + " nodes");
            }
        }
        System.out.println("✓ All nodes added to graph\n");
        
        // Step 7: Analyze connectivity - THIS SHOWS THE BUG
        System.out.println("=== CONNECTIVITY ANALYSIS ===");
        analyzeConnectivity(index);
        
        // Cleanup
        builder.close();
    }
    
    private static void analyzeConnectivity(OnHeapGraphIndex index) {
        var view = index.getView();
        int totalConnections = 0;
        int nodesWithZeroConnections = 0;
        int nodesWithConnections = 0;
        
        System.out.println("\nDetailed connectivity for first 10 nodes:");
        for (int i = 0; i < Math.min(10, index.size()); i++) {
            var neighbors = view.getNeighborsIterator(i, 0);
            int count = 0;
            while (neighbors.hasNext()) {
                neighbors.nextInt();
                count++;
            }
            System.out.println("  Node " + i + ": " + count + " connections");
            
            if (count == 0) {
                nodesWithZeroConnections++;
            } else {
                nodesWithConnections++;
            }
            totalConnections += count;
        }
        
        // Check all remaining nodes
        for (int i = 10; i < index.size(); i++) {
            var neighbors = view.getNeighborsIterator(i, 0);
            int count = 0;
            while (neighbors.hasNext()) {
                neighbors.nextInt();
                count++;
            }
            
            if (count == 0) {
                nodesWithZeroConnections++;
            } else {
                nodesWithConnections++;
            }
            totalConnections += count;
        }
        
        System.out.println("\n=== SUMMARY ===");
        System.out.println("Total nodes: " + index.size());
        System.out.println("Nodes with connections: " + nodesWithConnections);
        System.out.println("Nodes with ZERO connections: " + nodesWithZeroConnections);
        System.out.println("Average connections per node: " + 
                String.format("%.2f", totalConnections / (double) index.size()));
        System.out.println("\nEXPECTED: ~16 connections per node");
        System.out.println("ACTUAL: Only node 0 has connections, rest have 0");
    }
}
