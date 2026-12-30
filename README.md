# Java Job Aggregator

A Spring Boot application that searches and ranks IT and tech vacancies from Adzuna, Jooble, LinkedIn, Glassdoor, and Indeed. The last three sources use OpenWeb Ninja's Real-Time Jobs Data API.

## Features

- Search IT and tech jobs by city or region (e.g. `Dallas`, `New York`, `Remote`)
- Optionally narrow results by job title or keyword, such as Java Developer, Data Analyst, QA Engineer, or DevOps
- Filter the backend search by category, seniority, work type, or a derived tag
- Relevance-first sorting - title, description, location, and optional preferences determine result order
- Duplicate removal based on title, company, and location when those values are available
- Source badge on each posting
- Provider failure handling: successful results are returned and provider failures are logged
- Up to 250 results each from Adzuna and Jooble, plus one page per OpenWeb Ninja source per search
- Clean web UI with results rendered as job cards

## How It Works

On startup, Spring Boot reads `application.properties` and `.env`, binds the `app.*` values to `AppConfig`, creates the application beans, and starts an embedded Tomcat server.

The browser sends a request to `/search`, which `JobSearchController` handles. The service collects results from the configured providers, classifies and filters IT vacancies, sorts them, and removes duplicates. Provider searches share a pool of up to five threads.

## Architecture

Under `src/main/java/com/dmytro/aggregator/`:

- `AggregatorApplication` — Spring Boot entry point in the root package, so component scanning and tests cover every subpackage
- `app/` — configuration properties (`AppConfig`) and provider bean registration (`ProviderConfig`)
- `api/` — REST controller for `/search`
- `api/response/` — search and error response objects
- `provider/` — job provider interface and API integrations
- `search/` — search service, criteria, results, and sort options
- `classification/`, `ranking/`, `deduplication/` — job classification, scoring, and duplicate removal
- `domain/` — job posting model

The web interface is in `src/main/resources/static/`. Spring Boot serves it from `/`.

## Adding a Job Provider

`JobProvider` is the shared adapter contract for external job sources. Every provider must:

1. Implement `getSourceName()` with the source label displayed for its postings, for example `Adzuna`.
2. Implement `getJobPostings(location, position)` and translate those generic search inputs into its API request.
3. Map API results into the common `JobPosting` fields, such as title, company, city, URL, description, category, and employment data when available.

Register a new provider by adding a `@Bean` method for it in `ProviderConfig`. Spring injects every `JobProvider` bean into `ExternalJobSearch`, so no other class needs to change. Use `@ConditionalOnExpression` to enable the provider only when its API key is set. The search assigns the provider `source`, combines all returned postings, applies the current IT/tech scope and filters, sorts the combined result list by relevance, and removes duplicates across providers.

The application always configures Adzuna. It enables Jooble with `JOOBLE_API_KEY` and registers three independent instances of `OpenWebNinjaJobProvider` with `OPENWEBNINJA_API_KEY`.

## Getting Started

**Prerequisites:** Java 21, Maven

Create the required Adzuna credentials. Copy the example only if you do not already have a local `.env` file.

```bash
cp -n .env.example .env
```

Then edit `.env`:

```text
ADZUNA_APP_ID=your_real_app_id
ADZUNA_APP_KEY=your_real_app_key
JOOBLE_API_KEY=
OPENWEBNINJA_API_KEY=
SERVER_PORT=8080
ADZUNA_COUNTRY=us
```

Both `JOOBLE_API_KEY` and `OPENWEBNINJA_API_KEY` are optional. Leave either key blank to disable its sources.

Real environment variables can still override values from `.env` when needed.

```bash
# Build
mvn compile

# Run the web server
mvn spring-boot:run
```

The server starts at `http://localhost:8080` by default. Open that address in your browser.

## Enable and test OpenWeb Ninja

1. Sign in to [OpenWeb Ninja](https://app.openwebninja.com/api/realtime-jobs-data), subscribe to **Real-Time Jobs Data API**, and [copy your portal API key](https://www.openwebninja.com/help/get-an-api-key).
2. Open the existing `.env` in the project root. Add or update `OPENWEBNINJA_API_KEY=your_key_here`, replacing `your_key_here` with the key. Keep the Adzuna and Jooble settings. Never put the real key in `.env.example` or browser code.
3. Stop any running server with Ctrl+C. From the project root, run `mvn spring-boot:run`. Look for `Enabled job providers: [...]` in the console. LinkedIn, Glassdoor, and Indeed in that list confirm the key was loaded. The first search tests API access. 
4. Open [a sample search for Data Engineer in Chicago](http://localhost:8080/search?location=Chicago%2C%20IL&position=data%20engineer) or use the web form at [localhost:8080](http://localhost:8080) with no extra filters. Use your configured port if different. Each search makes three OpenWeb Ninja requests, one per source. The **Load More** button uses the same results.
5. Check the console for `OpenWeb Ninja <source> returned <number> jobs.` for each source. Check `jobs[].source` in the JSON or the source badges in the UI. The counts in the console come before IT filtering, ranking, and deduplication, so some sources may have no visible cards.
6. If LinkedIn, Glassdoor, and Indeed are missing from `Enabled job providers`, the key was not loaded: check the working directory and key name, then restart. Provider failures are logged as `WARN Search failed for provider <source>` with the cause. Set `LOG_LEVEL=DEBUG` to see per-page requests from Adzuna and Jooble. For HTTP 401 or 403, check the key and API subscription. For HTTP 429, check [usage and limits](https://www.openwebninja.com/help/check-usage) before retrying. If one source fails, the others can still return jobs. 

## Search API

```
GET /search?location={city}&position={job_title_or_keyword}&category={category}&seniority={level}&preferredSeniority={level}&workType={type}&preferredWorkType={type}&preferredEmploymentType={type}&preferredEmploymentSchedule={schedule}&tag={tag}&minimumSalary={amount_or_available}&postedWithinDays={days}&sort={mode}
```

| Parameter  | Description                          | Example       |
|------------|--------------------------------------|---------------|
| `location` | City or region to search jobs in     | `Dallas`      |
| `position` | Optional job title or keyword; omitted for a broad IT/tech search | `data analyst` |
| `category` | Optional provider category text | `IT Jobs` |
| `seniority` | Optional derived level: `internship`, `junior`, `mid`, `senior`, or `lead` | `junior` |
| `preferredSeniority` | Optional preferred level used to rank matching jobs without filtering other levels out | `junior` |
| `workType` | Optional derived work type: `remote`, `hybrid`, or `onsite` | `remote` |
| `preferredWorkType` | Optional preferred work type used to rank matching jobs without filtering other types out | `remote` |
| `preferredEmploymentType` | Optional contract type preference from provider data: `permanent` or `contract` | `contract` |
| `preferredEmploymentSchedule` | Optional schedule preference from provider data: `full-time` or `part-time` | `full-time` |
| `tag` | Optional derived characteristic, currently values such as `tech`, seniority, or work type | `remote` |
| `minimumSalary` | Optional salary filter; use `available` for postings with listed salary or a number for minimum salary | `100000` |
| `postedWithinDays` | Optional freshness filter in days | `7` |
| `sort` | Optional result order: `relevance`, `newest`, `salary`, or `company`; defaults to `relevance` | `newest` |

The current version returns only postings identified as IT or tech-related. Omitting `position` uses Adzuna's IT category, Jooble's broad tech keywords, and `information technology` for the three OpenWeb Ninja searches. Searches for specific roles such as QA or Data Engineer use the supplied keywords.

The current web form sends `location`, `position`, `sort`, `workType`, `seniority`, `minimumSalary`, and `postedWithinDays`. Additional backend-only parameters such as `category`, `tag`, `preferredSeniority`, `preferredWorkType`, `preferredEmploymentType`, and `preferredEmploymentSchedule` are available through the API.

Returns a standard JSON response object:

```json
{
  "jobs": [
    {
      "title": "Java Developer",
      "company": "Acme Corp",
      "location": "Dallas",
      "url": "https://...",
      "website": "adzuna.com",
      "source": "Adzuna",
      "salary": "$100,000 - $130,000"
    }
  ],
  "warnings": []
}
```

Frontend code should read jobs from `response.jobs`.

The response includes jobs from providers that completed successfully. If no jobs are available, `jobs` is empty. Provider failures are logged on the server. `warnings` is an empty array retained for existing clients.

Error responses use HTTP status `400` or `500` and contain a message:

```json
{
  "message": "Location is required."
}
```

## Dependencies

| Library        | Purpose                        |
|----------------|-------------------------------|
| `spring-boot-starter-web` | Embedded Tomcat, Spring MVC, and Jackson JSON serialization of backend API responses |
| `org.json`     | JSON parsing of provider API responses |
| `spring-boot-starter-test` | Testing support (test scope) |
