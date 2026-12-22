package app;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import api.response.ErrorResponse;
import api.response.JobSearchResponse;
import api.response.JobSearchResult;
import domain.JobPosting;
import provider.AdzunaJobProvider;
import provider.JobProvider;
import provider.JoobleJobProvider;
import provider.OpenWebNinjaJobProvider;
import provider.ProviderException;
import search.JobSearchCriteria;
import search.JobSearchOutcome;
import search.JobSearchService;
import search.DefaultJobSearchService;
import search.JobSortOption;

public class WebServer {

    public static void main(String[] args) throws IOException {
        AppConfig config = AppConfig.fromEnvironment();
        int port = config.serverPort();
        String serverUrl = "http://localhost:" + port;

        JobSearchService jobSearchService = new DefaultJobSearchService(createJobProviders(config));
        
        // Create HTTP server
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        
        // Routes
        server.createContext("/", new StaticFileHandler());
        server.createContext("/search", new SearchHandler(jobSearchService));
        
        server.setExecutor(null);
        server.start();
        
        System.out.println("🚀 Server started at " + serverUrl);
        System.out.println("📂 Serving files from: src/main/resources/view/");
        System.out.println("Press Ctrl+C to stop");
        
        // Automatically open browser
        openBrowser(serverUrl);
    }

    private static JobProvider[] createJobProviders(AppConfig config) {
        List<JobProvider> providers = new ArrayList<>();
        providers.add(new AdzunaJobProvider(
                config.adzunaAppId(),
                config.adzunaAppKey(),
                config.adzunaCountry()
        ));

        if (!config.joobleApiKey().isBlank()) {
            providers.add(new JoobleJobProvider(config.joobleApiKey()));
            System.out.println("Jooble provider enabled.");
        } else {
            System.out.println("Jooble provider disabled: JOOBLE_API_KEY is not set.");
        }

        if (!config.openWebNinjaApiKey().isBlank()) {
            for (OpenWebNinjaJobProvider.Source source : OpenWebNinjaJobProvider.Source.values()) {
                providers.add(new OpenWebNinjaJobProvider(config.openWebNinjaApiKey(), source));
            }
            System.out.println("OpenWeb Ninja enabled: LinkedIn, Glassdoor, Indeed.");
        } else {
            System.out.println("OpenWeb Ninja disabled: OPENWEBNINJA_API_KEY is not set.");
        }

        return providers.toArray(new JobProvider[0]);
    }

    static class StaticFileHandler implements HttpHandler{
        @Override
        public void handle(HttpExchange exchange) throws IOException{
            String path = exchange.getRequestURI().getPath();

            if(path.equals("/")){
                path = "/index.html";
            }

            String filePath = "src/main/resources/view" + path;
            File file = new File(filePath);

            if(file.exists()){
                String contentType = getContentType(filePath);
                byte[] content = Files.readAllBytes(file.toPath());

                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(200, content.length);
                OutputStream os = exchange.getResponseBody();
                os.write(content);
                os.close();
            } else {
                String response = "404 (Not Found)/n";
                exchange.sendResponseHeaders(404, response.length());
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
            }
        }

        private String getContentType(String path) {
            if (path.endsWith(".html")) return "text/html";
            if (path.endsWith(".css")) return "text/css";
            if (path.endsWith(".js")) return "application/javascript";
            return "text/plain";
        }
    }

    public static class SearchHandler implements HttpHandler{
        private final JobSearchService jobSearchService;
        private final ObjectMapper objectMapper = new ObjectMapper();

        public SearchHandler(JobSearchService jobSearchService) {
            this.jobSearchService = jobSearchService;
        }

        public void handle(HttpExchange exchange) throws IOException{
            Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());

            String location = params.get("location");
            String position = params.getOrDefault("position", "");
            String category = params.getOrDefault("category", "");
            String seniority = params.getOrDefault("seniority", "");
            String workType = params.getOrDefault("workType", "");
            String tag = params.getOrDefault("tag", "");
            String preferredSeniority = params.getOrDefault("preferredSeniority", "");
            String preferredWorkType = params.getOrDefault("preferredWorkType", "");
            String preferredEmploymentType = params.getOrDefault("preferredEmploymentType", "");
            String preferredEmploymentSchedule = params.getOrDefault("preferredEmploymentSchedule", "");
            String minimumSalary = params.getOrDefault("minimumSalary", "");
            String postedWithinDays = params.getOrDefault("postedWithinDays", "");
            String sort = params.getOrDefault("sort", "");

            if (location == null || location.isBlank()) {
                sendJson(exchange, 400, new ErrorResponse("Location is required."));
                return;
            }

            location = location.trim();
            position = position.trim();
            JobSortOption sortOption;
            try {
                sortOption = JobSortOption.fromApiValue(sort);
            } catch (IllegalArgumentException e) {
                sendJson(exchange, 400, new ErrorResponse(
                        "Unsupported sort option. Supported values: " + JobSortOption.supportedApiValues() + "."
                ));
                return;
            }
            JobSearchCriteria criteria = new JobSearchCriteria(
                    location,
                    position,
                    category,
                    seniority,
                    workType,
                    tag,
                    preferredSeniority,
                    preferredWorkType,
                    preferredEmploymentType,
                    preferredEmploymentSchedule,
                    minimumSalary,
                    postedWithinDays,
                    sortOption
            );
            String searchRequestMessage = """
                    Search request:
                    location=%s
                    position=%s
                    seniority=%s
                    preferredSeniority=%s
                    workType=%s
                    preferredWorkType=%s
                    preferredEmploymentType=%s
                    preferredEmploymentSchedule=%s
                    minimumSalary=%s
                    postedWithinDays=%s
                    sort=%s
                    """.formatted(
                    location,
                    position,
                    criteria.seniority(),
                    criteria.preferredSeniority(),
                    criteria.workType(),
                    criteria.preferredWorkType(),
                    criteria.preferredEmploymentType(),
                    criteria.preferredEmploymentSchedule(),
                    criteria.minimumSalary(),
                    criteria.postedWithinDays(),
                    criteria.sortOption().apiValue()
            );

            System.out.println(searchRequestMessage);

            try {
                JobSearchOutcome outcome = jobSearchService.search(criteria);
                List<JobSearchResult> jobResults = toResponse(outcome.jobs());
                sendJson(exchange, 200, new JobSearchResponse(jobResults, outcome.warnings()));
            } catch (ProviderException e) {
                System.out.println("Job provider error: " + e.getMessage());
                sendJson(exchange, 500, new ErrorResponse("Unable to fetch jobs right now. Please try again later."));
            } catch (Exception e) {
                System.out.println("Unexpected search error: " + e.getClass().getSimpleName());
                sendJson(exchange, 500, new ErrorResponse("Unable to fetch jobs right now. Please try again later."));
            }
        }
        

        private Map<String, String> parseQuery(String query){
            Map<String, String> result = new HashMap<>();
            if(query == null) return result;
            
            for(String param : query.split("&")){
                String[] pair = param.split("=", 2);
                if(pair.length > 1){
                    try{
                        result.put(
                            URLDecoder.decode(pair[0], "UTF-8"), 
                            URLDecoder.decode(pair[1], "UTF-8")
                        );
                    } catch(UnsupportedEncodingException e){
                        System.out.println("Unable to decode query parameter.");
                    }
                }
            }
            return result;
        }

        private List<JobSearchResult> toResponse(List<JobPosting> jobs) {
            List<JobSearchResult> response = new ArrayList<>();
            for (JobPosting job : jobs) {
                response.add(JobSearchResult.from(job));
            }
            return response;
        }

        private void sendJson(HttpExchange exchange, int statusCode, Object response) throws IOException {
            byte[] jsonResponse = objectMapper.writeValueAsBytes(response);

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(statusCode, jsonResponse.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(jsonResponse);
            }
        }
    }
    
    private static void openBrowser(String url) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                Runtime.getRuntime().exec(new String[]{"rundll32", "url.dll,FileProtocolHandler", url});
            } else if (os.contains("mac")) {
                Runtime.getRuntime().exec(new String[]{"open", url});
            } else if (os.contains("nix") || os.contains("nux")) {
                Runtime.getRuntime().exec(new String[]{"xdg-open", url});
            }
        } catch (IOException e) {
            System.out.println("Please open manually: " + url);
        }
    }
}
