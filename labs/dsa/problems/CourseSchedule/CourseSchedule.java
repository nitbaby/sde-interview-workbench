import java.util.*;

/*
 * COURSE SCHEDULE  (pattern: topological sort / cycle detection in a directed graph)
 * LeetCode: "Course Schedule"  https://leetcode.com/problems/course-schedule/
 *
 * There are numCourses courses labelled 0..numCourses-1. prerequisites[i] = {a, b}
 * means you must take b before a. Return true if you can finish all courses
 * (i.e. the prerequisite graph has no cycle).
 *
 * Constraints: 1 <= numCourses <= 100_000, up to 200_000 prerequisites, pairs may repeat.
 *
 * Examples:
 *   numCourses=2, [[1,0]]        -> true
 *   numCourses=2, [[1,0],[0,1]]  -> false
 *
 * Hints:
 *   1. Model it as a directed graph b -> a. Finishing all courses is possible iff there is no cycle.
 *   2. Kahn's algorithm: compute in-degrees, start a queue with in-degree 0 nodes.
 *   3. Pop a node, decrement its neighbours' in-degree, enqueue those that hit 0. Answer = processed == numCourses.
 *
 * Expected: O(V + E) time, O(V + E) space.
 */
public class CourseSchedule {
    public boolean canFinish(int numCourses, int[][] prerequisites) {
        throw new UnsupportedOperationException("TODO");
    }
}
