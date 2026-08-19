
resource "aws_ecs_service" "elasticsearch_service" {
  name            = "elasticsearch-service"
  cluster         = "gy-ap-pdp-ecs-2"  # 请替换为您的ECS集群名称
  task_definition = "elasticsearch"                 # 使用现有的"elasticsearch"任务定义
  desired_count   = 1                       # 根据需要调整所需任务数量
  launch_type     = "FARGATE"               # 或 "EC2"，根据您的需求

  network_configuration {
    subnets = [
      "subnet-0f200b1e8a4a8af7e",  # 子网1（如 us-east-1a）
      #"subnet-0a65bbc643f57acd6",    # 子网2（如 us-east-1b）
      # 可继续添加更多子网
    ]
    security_groups  = ["sg-0f9726e869f6564cc"]
    assign_public_ip = false  # 禁用公网IP
  }

  service_connect_configuration {
    enabled   = true
    namespace = "arn:aws:servicediscovery:us-east-1:417518835493:namespace/ns-yzmo2sevjk7o6dsj"
    
    service {
      port_name      = "es-port-1"
      discovery_name = "es-service"
      client_alias {
        port = 9200
      }
 
    }
  }

  #load_balancer {
  #  target_group_arn = "your-target-group-arn"  # 如果需要负载均衡，请提供目标组ARN
  #  container_name   = "elasticsearch"                  # 容器名称
  #  container_port   = 80                       # 容器端口
  #}

  # 启用日志收集
  depends_on = [aws_cloudwatch_log_group.elasticsearch_logs]
}

# 创建CloudWatch日志组
resource "aws_cloudwatch_log_group" "elasticsearch_logs" {
  name              = "/ecs/elasticsearch-service"
  retention_in_days = 30  # 设置日志保留天数
}

