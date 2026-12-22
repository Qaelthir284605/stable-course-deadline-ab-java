package example;

public final class EdtechAbServiceTest {
    public static void main(String[] args) {
        EdtechAbService.Course course = new EdtechAbService.Course("c1", "Fractions", "deadline-test");
        EdtechAbService.Learner learner = new EdtechAbService.Learner("learner-17", "Mina");
        EdtechAbService service = new EdtechAbService(null);
        EdtechAbService.DeliveryPlan first = service.plan(course, learner);
        EdtechAbService.DeliveryPlan second = service.plan(course, learner);
        if (!first.equals(second)) throw new AssertionError("the same learner must keep the same assignment");
        if (!first.experience().equals("guided-deadline") && !first.experience().equals("self-paced-deadline")) {
            throw new AssertionError("unexpected experience");
        }
        System.out.println(first);
    }
}
