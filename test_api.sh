#!/bin/bash

# 抽奖系统API测试脚本
# 使用方法: ./test_api.sh

BASE_URL="http://localhost:8080/api/lottery"

echo "=== 抽奖系统API测试 ==="
echo "基础URL: $BASE_URL"
echo ""

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 测试函数
test_api() {
    local method=$1
    local url=$2
    local data=$3
    local description=$4

    echo -e "${YELLOW}测试: $description${NC}"
    echo "请求: $method $url"

    if [ "$method" = "POST" ]; then
        response=$(curl -s -w "\n%{http_code}" -X POST \
            -H "Content-Type: application/json" \
            -d "$data" \
            "$url")
    else
        response=$(curl -s -w "\n%{http_code}" "$url")
    fi

    # 分离响应体和状态码
    body=$(echo "$response" | head -n -1)
    status_code=$(echo "$response" | tail -n 1)

    if [ "$status_code" -eq 200 ]; then
        echo -e "${GREEN}✓ 成功 (HTTP $status_code)${NC}"
        echo "响应: $body" | jq . 2>/dev/null || echo "响应: $body"
    else
        echo -e "${RED}✗ 失败 (HTTP $status_code)${NC}"
        echo "响应: $body"
    fi
    echo ""
}

# 等待服务启动
echo "检查服务状态..."
for i in {1..30}; do
    if curl -s "$BASE_URL/health" > /dev/null 2>&1; then
        echo -e "${GREEN}✓ 服务已启动${NC}"
        break
    fi
    if [ $i -eq 30 ]; then
        echo -e "${RED}✗ 服务启动超时，请检查应用是否正常运行${NC}"
        exit 1
    fi
    echo "等待服务启动... ($i/30)"
    sleep 2
done
echo ""

# 1. 健康检查
test_api "GET" "$BASE_URL/health" "" "健康检查"

# 2. 获取活动列表
test_api "GET" "$BASE_URL/activities" "" "获取活动列表"

# 3. 获取活动详情
test_api "GET" "$BASE_URL/activities/1" "" "获取活动详情"

# 4. 获取活动奖品列表
test_api "GET" "$BASE_URL/activities/1/products" "" "获取活动奖品列表"

# 5. 执行抽奖 - 用户1
lottery_request1='{
  "userId": 1,
  "activityId": 1,
  "requestId": "'$(uuidgen)'",
  "clientIp": "127.0.0.1",
  "userAgent": "Test-Script/1.0"
}'
test_api "POST" "$BASE_URL/draw" "$lottery_request1" "用户1抽奖"

# 6. 执行抽奖 - 用户2
lottery_request2='{
  "userId": 2,
  "activityId": 1,
  "requestId": "'$(uuidgen)'",
  "clientIp": "127.0.0.1",
  "userAgent": "Test-Script/1.0"
}'
test_api "POST" "$BASE_URL/draw" "$lottery_request2" "用户2抽奖"

# 7. 执行抽奖 - 用户3
lottery_request3='{
  "userId": 3,
  "activityId": 1,
  "requestId": "'$(uuidgen)'",
  "clientIp": "127.0.0.1",
  "userAgent": "Test-Script/1.0"
}'
test_api "POST" "$BASE_URL/draw" "$lottery_request3" "用户3抽奖"

# 8. 测试幂等性 - 重复请求
request_id=$(uuidgen)
idempotent_request='{
  "userId": 1,
  "activityId": 1,
  "requestId": "'$request_id'",
  "clientIp": "127.0.0.1",
  "userAgent": "Test-Script/1.0"
}'

echo -e "${YELLOW}测试幂等性 - 发送相同requestId的两次请求${NC}"
test_api "POST" "$BASE_URL/draw" "$idempotent_request" "幂等性测试 - 第一次请求"
test_api "POST" "$BASE_URL/draw" "$idempotent_request" "幂等性测试 - 第二次请求"

# 9. 获取用户抽奖记录
test_api "GET" "$BASE_URL/records?userId=1" "" "获取用户1抽奖记录"

# 10. 获取活动统计信息
test_api "GET" "$BASE_URL/activities/1/statistics" "" "获取活动统计信息"

# 11. 获取补偿任务统计
test_api "GET" "$BASE_URL/compensation/statistics" "" "获取补偿任务统计"

echo -e "${GREEN}=== API测试完成 ===${NC}"
echo ""
echo "提示:"
echo "1. 如果某些测试失败，请检查数据库、Redis、RabbitMQ是否正常运行"
echo "2. 确保已执行数据初始化脚本"
echo "3. 可以多次运行此脚本来测试不同场景"
echo "4. 查看应用日志了解详细的执行情况"