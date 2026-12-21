# Java Job Aggregator

A Java application that searches and ranks IT and tech vacancies from Adzuna and Jooble.

## Features

- Search IT and tech jobs by city or region (e.g. `Dallas`, `New York`, `Remote`)
- Optionally narrow results by job title or keyword, such as Java Developer, Data Analyst, QA Engineer, or DevOps
- Filter the backend search by category, seniority, work type, or a derived tag
- Relevance-first sorting - title, description, location, and optional preferences determine result order
- Duplicate removal based on title, company, and location when those values are available
- Provider source included for each posting, currently `Adzuna` or `Jooble`
- Partial provider failure handling: successful provider results are still returned with warnings
- Up to 250 results fetched per provider per search (5 pages × 50 results)
- Clean web UI with results rendered as job cards
- Automatic browser launch on server start

## How It Works

The browser sends a request to `/search`. The service collects results from the configured providers, classifies and filters IT vacancies, sorts them, and removes duplicates. If a provider fails, results from the others are returned with a warning.

## Architecture

Under `src/main/java/`:

- `app/` — server entry point and configuration
- `api/response/` — search and error response objects
- `provider/` — job provider interface and API integrations
- `search/` — search service, criteria, results, and sort options
- `classification/`, `ranking/`, `deduplication/` — job classification, scoring, and duplicate removal
- `domain/` — job posting model

The web interface is in `src/main/resources/view/`.

## Adding a Job Provider

`JobProvider` is the shared adapter contract for external job sources. Every provider must:

1. Implement `getSourceName()` with the source label displayed for its postings, for example `Adzuna`.
2. Implement `getJobPostings(location, position)` and translate those generic search inputs into its API request.
3. Map API results into the common `JobPosting` fields, such as title, company, city, URL, description, category, and employment data when available.

Register a new provider by passing it to `JobSearchService` together with existing providers. The service assigns the provider `source`, combines all returned postings, applies the current IT/tech scope and filters, sorts the combined result list by relevance, and removes duplicates across providers.

The current application configures `AdzunaJobProvider` by default and enables `JoobleJobProvider` when `JOOBLE_API_KEY` is present. If one provider fails while another succeeds, `/search` still returns the available jobs and includes provider warnings in the response.

## Getting Started

**Prerequisites:** Java 21, Maven

Create provider API credentials, copy the example config, and fill in your real credentials:

```bash
cp .env.example .env
```

Then edit `.env`:

```text
ADZUNA_APP_ID=your_real_app_id
ADZUNA_APP_KEY=your_real_app_key
JOOBLE_API_KEY=your_real_jooble_api_key
SERVER_PORT=8080
ADZUNA_COUNTRY=us
```

`JOOBLE_API_KEY` enables the Jooble provider. If it is blank, the app still runs with Adzuna only.

Real environment variables can still override values from `.env` when needed.

```bash
# Build
mvn compile

# Run the web server
mvn exec:java
```

The server starts at `http://localhost:8080` by default and opens in your default browser automatically.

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

The current version returns only postings identified as IT or tech-related. Omitting `position` queries Adzuna's broad IT category and Jooble's broad IT/tech keyword query in the selected location instead of silently forcing one particular role such as Java Developer. Searches for specific roles such as QA or Data Engineer still use their role keywords.

The current web form sends `location`, `position`, `sort`, `workType`, `seniority`, `minimumSalary`, and `postedWithinDays`. Additional backend-only parameters such as `category`, `tag`, `preferredSeniority`, `preferredWorkType`, `preferredEmploymentType`, and `preferredEmploymentSchedule` are available through the API.

Returns a standard JSON response object:

```json
{
  "success": true,
  "count": 1,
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

If one provider fails, the response can still contain results from the others and a message in `warnings`.

Error responses use the same standard shape:

```json
{
  "success": false,
  "message": "Location is required."
}
```

## Dependencies

| Library        | Purpose                        |
|----------------|-------------------------------|
| `org.json`     | JSON parsing of provider API responses |
| `jackson-databind` | JSON serialization of backend API responses |
