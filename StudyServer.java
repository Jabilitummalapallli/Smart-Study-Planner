import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class StudyServer {

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8082), 0
        );

        // Open HTML webpage
        server.createContext("/", exchange -> {

            byte[] page = Files.readAllBytes(
                Path.of("index.html")
            );

            exchange.getResponseHeaders().set(
                "Content-Type", "text/html; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, page.length);
            exchange.getResponseBody().write(page);
            exchange.close();
        });

        // Generate study recommendations
        server.createContext("/recommend", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                exchange.sendResponseHeaders(405, -1);
                exchange.close();
                return;
            }

            String body = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
            );

            Map<String, String> data = new HashMap<>();

            for (String pair : body.split("&")) {

                String[] parts = pair.split("=", 2);

                if (parts.length == 2) {
                    data.put(
                        URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                    );
                }
            }

            String[] subjects = {"Deep learning", "Data Visualization", "NLP","DevOps"};

            try {

                double hours = Double.parseDouble(data.get("hours"));

                if (hours <= 0 || hours > 24) {
                    throw new IllegalArgumentException();
                }

                double[] marks = new double[4];
                double[] weights = new double[4];

                double totalWeight = 0;

                for (int i = 0; i < 4; i++) {

                    marks[i] = Double.parseDouble(
                        data.get("mark" + i)
                    );

                    if (marks[i] < 0 || marks[i] > 30) {
                        throw new IllegalArgumentException();
                    }

                    weights[i] = Math.max(1, 30 - marks[i]);

                    totalWeight += weights[i];
                }

                StringBuilder result = new StringBuilder();

                result.append("YOUR PERSONALIZED STUDY PLAN\n\n");

                for (int i = 0; i < 4; i++) {

                    double studyTime =
                        hours * weights[i] / totalWeight;

                    String priority;

                    if (marks[i] < 12) {
                        priority = "HIGH PRIORITY";
                    } else if (marks[i] < 21) {
                        priority = "MEDIUM PRIORITY";
                    } else {
                        priority = "LOW PRIORITY";
                    }

                    result.append(subjects[i])
                          .append("\nPriority: ")
                          .append(priority)
                          .append("\nMarks: ")
                          .append(marks[i])
                          .append("/30")
                          .append("\nRecommended Study Time: ")
                          .append(String.format("%.2f", studyTime))
                          .append(" hours\n\n");
                }

                result.append("Total Study Hours: ")
                      .append(hours);

                byte[] response = result.toString().getBytes(
                    StandardCharsets.UTF_8
                );

                exchange.getResponseHeaders().set(
                    "Content-Type", "text/plain; charset=UTF-8"
                );

                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);

            } catch (Exception e) {

                byte[] response = "Invalid input! Check your marks and study hours."
                    .getBytes(StandardCharsets.UTF_8);

                exchange.sendResponseHeaders(400, response.length);
                exchange.getResponseBody().write(response);

            } finally {
                exchange.close();
            }
        });

        server.start();

        System.out.println("Smart Study Server Started!");
        System.out.println("Open http://localhost:8082");
    }
}