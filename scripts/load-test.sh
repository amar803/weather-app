#!/bin/bash

echo "==================================="
echo "Starting Load Test"
echo "==================================="

CITIES=("London" "New York" "Tokyo" "Paris" "Sydney" "Mumbai" "Moscow" "Cairo" "Rio" "Cape Town")

# Function to make concurrent requests
make_requests() {
    for i in {1..5}; do
        CITY=${CITIES[$RANDOM % ${#CITIES[@]}]}
        curl -s "http://localhost:8080/api/weather/${CITY// /%20}" > /dev/null &
        echo "→ Request sent for $CITY"
    done
}

echo -e "\nSending 50 concurrent requests in batches..."
for round in {1..10}; do
    echo -e "\nRound $round: Sending requests..."
    make_requests
    sleep 1
done

echo -e "\nWaiting for all requests to complete..."
wait

echo -e "\n${GREEN}Load test completed${NC}"
echo -e "\nCheck monitoring endpoints:"
echo "- Health: http://localhost:8080/manage/health"
echo "- Metrics: http://localhost:8080/manage/metrics"
echo "- Thread dump: http://localhost:8080/manage/threaddump"