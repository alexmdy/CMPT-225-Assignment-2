import java.util.List;

/**
 * Part 4: the registrar's office. It keeps every student and every course,
 * and handles enrolling, dropping and the waitlists.
 *
 *   students   every student, by student id      HashTable: exact lookups in O(1)
 *   catalog    every course, by course code      AVLTree: lookups in O(log n),
 *                                                plus listings in code order
 *
 * Each Course keeps its own enrolled table, waitlist heap and waitlisted table.
 * When a method throws an exception, it must not change anything.
 */
public class Registrar {

    private final HashTable<String, Student> students = new HashTable<>();
    private final AVLTree<String, Course> catalog = new AVLTree<>();
    private int nextRequestNumber = 1;   // the request number for the next student put on a waitlist

    /**
     * Registers a new student.
     *
     * @throws IllegalArgumentException if credits < 0 or a student with this id already exists
     */
    public void addStudent(String id, String name, int credits) {
        if (credits < 0) {
            throw new IllegalArgumentException("credits must not be negative: " + credits);
        }
        if (students.containsKey(id)) {
            throw new IllegalArgumentException("a student with id " + id + " already exists");
        }
        students.put(id, new Student(id, name, credits));
    }

    /**
     * Adds a new course to the catalog.
     *
     * @throws IllegalArgumentException if capacity < 1 or a course with this code already exists
     */
    public void addCourse(String code, String title, int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("a course needs at least 1 seat: " + capacity);
        }
        if (catalog.containsKey(code)) {
            throw new IllegalArgumentException("course " + code + " already exists");
        }
        catalog.put(code, new Course(code, title, capacity));
    }

    /** Returns the student with this id, or null if there is none. */
    public Student findStudent(String id) {
        return students.get(id);
    }

    /** Returns the course with this code, or null if there is none. */
    public Course findCourse(String code) {
        return catalog.get(code);
    }

    /** Returns the number of registered students. */
    public int studentCount() {
        return students.size();
    }

    /** Returns the number of courses in the catalog. */
    public int courseCount() {
        return catalog.size();
    }

    /**
     * Enrolls the student in the course if it has a free seat (returns true);
     * otherwise puts the student on the course's waitlist (returns false).
     * A student put on the waitlist gets the next request number (1, 2, 3, ...)
     * and goes into both the course's waitlist heap and its waitlisted table.
     *
     * @throws IllegalArgumentException if there is no such student or no such course
     * @throws IllegalStateException if the student is already enrolled in the course or already on its waitlist
     */
    public boolean enroll(String studentId, String courseCode) {
        Student student = requireStudent(studentId);
        Course course = requireCourse(courseCode);
        if (course.getEnrolled().containsKey(studentId)) {
            throw new IllegalStateException(studentId + " is already enrolled in " + courseCode);
        }
        if (course.getWaitlisted().containsKey(studentId)) {
            throw new IllegalStateException(studentId + " is already on the waitlist for " + courseCode);
        }
        if (!course.isFull()) {
            course.getEnrolled().put(studentId, student);
            return true;
        }
        course.getWaitlist().add(new WaitlistEntry(student, nextRequestNumber));
        course.getWaitlisted().put(studentId, student);
        nextRequestNumber++;
        return false;
    }

    /**
     * Removes the student from the course. If the waitlist is not empty, the
     * waitlisted student with the highest priority takes the free seat (leaving
     * both the waitlist heap and the waitlisted table) and is returned;
     * otherwise returns null.
     *
     * @throws IllegalArgumentException if there is no such student or no such course
     * @throws IllegalStateException if the student is not enrolled in the course
     *         (a student who is only on the waitlist cannot drop it)
     */
    public Student drop(String studentId, String courseCode) {
        requireStudent(studentId);
        Course course = requireCourse(courseCode);
        if (!course.getEnrolled().containsKey(studentId)) {
            throw new IllegalStateException(studentId + " is not enrolled in " + courseCode);
        }
        course.getEnrolled().remove(studentId);
        if (course.getWaitlist().isEmpty()) {
            return null;
        }
        Student promoted = course.getWaitlist().removeMin().getStudent();
        course.getWaitlisted().remove(promoted.getId());
        course.getEnrolled().put(promoted.getId(), promoted);
        return promoted;
    }

    /** Returns every course, in order of course code. */
    public List<Course> listCourses() {
        return catalog.valuesInOrder();
    }

    /** Returns the courses with fromCode <= code <= toCode, in order of course code. */
    public List<Course> listCourses(String fromCode, String toCode) {
        return catalog.valuesInRange(fromCode, toCode);
    }

    /**
     * Returns the students enrolled in the course, in no particular order.
     *
     * @throws IllegalArgumentException if there is no such course
     */
    public List<Student> roster(String courseCode) {
        return requireCourse(courseCode).getEnrolled().values();
    }

    /**
     * Returns the course's waitlist in priority order (the next student to get
     * a seat first), without changing it.
     *
     * @throws IllegalArgumentException if there is no such course
     */
    public List<WaitlistEntry> waitlist(String courseCode) {
        return requireCourse(courseCode).getWaitlist().toSortedList();
    }

    // You may add private helper methods here.
    
    /**
     * Returns the student with this id
     *
     * throws IllegalArgumentException if such student doesn't exist
     */
    
    private Student requireStudent(String id) {
        Student student = students.get(id);
        if (student == null) {
            throw new IllegalArgumentException("no student with id " + id);
        }
        return student;
    }
    
    /**
     * Returns the course with this code
     *
     * throws IllegalArgumentException if such course doesn't exist
     */
    private Course requireCourse(String code) {
        Course course = catalog.get(code);
        if (course == null) {
            throw new IllegalArgumentException("no course " + code);
        }
        return course;
    }

    // ===================== Given methods: do not change =====================

    /** Describes the sizes and shapes of the data structures, for the app's "stats" command. */
    public String stats() {
        String text = "Students: " + students.size() + ", in a hash table with " + students.capacity()
                + " buckets (load factor " + students.loadFactor() + ")\n";
        int n = catalog.size();
        if (n == 0) {
            return text + "Courses:  0\n";
        }
        int shortest = 31 - Integer.numberOfLeadingZeros(n);   // floor(log2 n): the height of the shortest tree with n nodes
        return text + "Courses:  " + n + ", in an AVL tree of height " + catalog.height()
                + " (" + catalog.minKey() + " to " + catalog.maxKey() + ")\n"
                + "          The shortest possible tree with " + n + " nodes has height " + shortest
                + "; a plain BST could have height " + (n - 1) + ".\n";
    }

    /** Returns a drawing of the catalog's AVL tree, for the app's "tree" command. */
    public String catalogTree() {
        return catalog.toTreeString();
    }
}
