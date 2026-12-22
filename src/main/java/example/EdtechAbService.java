package example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Runnable course-delivery example: assignment and learner lookup share one Infrai client. */
public final class EdtechAbService {
    private final InfraiClient infrai;

    public EdtechAbService(InfraiClient infrai) {
        this.infrai = infrai;
    }

    public DeliveryPlan plan(Course course, Learner learner) {
        String bucket = stableBucket(course.experimentKey(), learner.id());
        String experience = bucket.compareTo("50") < 0 ? "guided-deadline" : "self-paced-deadline";
        int days = experience.equals("guided-deadline") ? 3 : 7;
        return new DeliveryPlan(course.id(), learner.id(), experience, days,
                "Educator report: " + learner.name() + " receives " + experience +
                        " for " + course.title() + "; deadline in " + days + " days.");
    }

    public String remoteFlag(String flagKey, String learnerId) throws Exception {
        return infrai.getValue(flagKey, learnerId);
    }

    public String learnerRecord(String learnerId) throws Exception {
        return infrai.getUser(learnerId);
    }

    static String stableBucket(String experimentKey, String learnerId) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((experimentKey + ":" + learnerId).getBytes(StandardCharsets.UTF_8));
            int value = Integer.parseInt(HexFormat.of().formatHex(digest, 0, 4), 16);
            return String.format("%02d", value % 100);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot assign a learner", e);
        }
    }

    public record Course(String id, String title, String experimentKey) {}
    public record Learner(String id, String name) {}
    public record DeliveryPlan(String courseId, String learnerId, String experience,
                                int deadlineDays, String educatorReport) {}

    public static void main(String[] args) throws Exception {
        String flagKey = args.length > 0 ? args[0] : System.getenv("INFRAI_FLAG_KEY");
        String learnerId = args.length > 1 ? args[1] : System.getenv("LEARNER_ID");
        if (flagKey == null || learnerId == null) {
            throw new IllegalArgumentException("Set INFRAI_FLAG_KEY and LEARNER_ID, or pass both arguments.");
        }
        String apiKey = System.getenv("INFRAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) throw new IllegalArgumentException("Set INFRAI_API_KEY.");
        InfraiClient client = new InfraiClient(apiKey);
        EdtechAbService service = new EdtechAbService(client);
        Course course = new Course("course-algebra-1", "Algebra I", "algebra-deadline-2026");
        Learner learner = new Learner(learnerId, "Learner " + learnerId);
        System.out.println(service.plan(course, learner));
        System.out.println("Infrai flag value: " + service.remoteFlag(flagKey, learnerId));
        System.out.println("Infrai learner record: " + service.learnerRecord(learnerId));
    }

    public static final class InfraiClient {
        private static final String BASE_URL = "https://api.infrai.cc";
        private static final String AUTHORIZATION_SCHEME = "Authorization: Bearer ";
        private final String apiKey;
        private final HttpClient http = HttpClient.newHttpClient();

        public InfraiClient(String apiKey) { this.apiKey = apiKey; }

        public String getValue(String key, String userId) throws Exception {
            return request("GET", "/v1/flags/get_value/" + encode(key) + "?user_id=" + encode(userId));
        }

        public String getUser(String userId) throws Exception {
            return request("GET", "/v1/auth/user/get/" + encode(userId));
        }

        private String request(String method, String path) throws Exception {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                    .header(AUTHORIZATION_SCHEME.substring(0, 13), AUTHORIZATION_SCHEME.substring(15) + apiKey)
                    .method(method, HttpRequest.BodyPublishers.noBody()).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            Matcher ok = Pattern.compile("\"ok\"\\s*:\\s*(true|false)").matcher(body);
            if (!ok.find() || !"true".equals(ok.group(1))) {
                Matcher error = Pattern.compile("\"error\"\\s*:\\s*(\\{.*?\\}|null)").matcher(body);
                throw new IllegalStateException("Infrai request rejected: " + (error.find() ? error.group(1) : body));
            }
            return body;
        }

        private static String encode(String value) { return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8); }
    }
}
