#!/bin/bash

echo "==================================="
echo "Weather Monitor Health Check"
echo "==================================="

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "\n${YELLOW}1. Checking Application Health${NC}"
HEALTH_STATUS=$(curl -s http://localhost:8080/manage/health)
if [[ $HEALTH_STATUS == *"UP"* ]]; then
    echo -e "${GREEN}✓ Application is UP${NC}"
else
    echo -e "${RED}✗ Application is DOWN${NC}"
fi

echo -e "\n${YELLOW}2. Checking Database Connection${NC}"
DB_STATUS=$(curl -s http://localhost:8080/manage/health/db | jq -r '.status' 2>/dev/null)
if [[ "$DB_STATUS" == "UP" ]]; then
    echo -e "${GREEN}✓ Database is connected${NC}"
else
    echo -e "${RED}✗ Database connection issue${NC}"
fi

echo -e "\n${YELLOW}3. Disk Space Usage${NC}"
df -h | grep -E 'Filesystem|/dev/' | awk '{print $1 " - " $5 " used"}'

echo -e "\n${YELLOW}4. Memory Usage${NC}"
free -h | grep -E 'Mem:|Swap:'

echo -e "\n${YELLOW}5. CPU Load Average${NC}"
uptime | awk -F'load average:' '{print $2}'

echo -e "\n${YELLOW}6. Recent Log Errors${NC}"
tail -n 5 logs/application.log | grep -i error || echo "No recent errors found"

echo -e "\n${YELLOW}7. Active Threads${NC}"
THREAD_COUNT=$(curl -s http://localhost:8080/manage/metrics/jvm.threads.live | jq '.measurements[0].value' 2>/dev/null)
echo "Active threads: $THREAD_COUNT"

echo -e "\n${YELLOW}8. Heap Memory Usage${NC}"
HEAP_USED=$(curl -s http://localhost:8080/manage/metrics/jvm.memory.used | jq '.measurements[0].value / 1024 / 1024 | floor' 2>/dev/null)
echo "Heap used: ${HEAP_USED} MB"

echo -e "\n==================================="