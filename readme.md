# Weather Monitor Application - Production Support Practice

## Prerequisites
- Java 17 or higher
- Docker and Docker Compose
- Maven 3.8+
- MySQL Client (optional)
- curl or Postman for API testing

## Quick Start Guide

### Step 1: Get OpenWeatherMap API Key
1. Go to https://openweathermap.org/api
2. Sign up for a free account
3. Get your API key from the dashboard

### Step 2: Update API Key
Edit `src/main/resources/application-dev.yml` and replace:
```yaml
weather:
  api:
    key: your-actual-api-key-here