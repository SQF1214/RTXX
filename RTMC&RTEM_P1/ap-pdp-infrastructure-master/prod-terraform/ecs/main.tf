terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 4.0"
    }
  }
}

provider "aws" {
  region = "us-east-1"
}

# 创建 Service Connect 命名空间
resource "aws_service_discovery_private_dns_namespace" "gy_local" {
  name        = "gy.local"
  description = "Service Connect namespace for gy.local"
  vpc         = "vpc-03d115406aff0569d"
}

# 创建 ECS 集群（简化核心配置）
resource "aws_ecs_cluster" "gy_ap_pdp_ecs" {
  name = "gy-ap-pdp-ecs-2"

  configuration {
    execute_command_configuration {
      logging = "DEFAULT"
    }
  }

  #service_connect_defaults {
  #  namespace = aws_service_discovery_private_dns_namespace.gy_local.arn
  #}

  setting {
    name  = "containerInsights"
    value = "disabled"
  }
}

# 使用独立资源配置容量提供者（推荐新方式）
resource "aws_ecs_cluster_capacity_providers" "gy_fargate_providers" {
  cluster_name = aws_ecs_cluster.gy_ap_pdp_ecs.name

  # 直接使用AWS托管的Fargate容量提供者
  capacity_providers = ["FARGATE", "FARGATE_SPOT"]

  default_capacity_provider_strategy {
    base              = 1
    weight            = 100
    capacity_provider = "FARGATE"
  }
}

# 输出重要信息
output "ecs_cluster_arn" {
  value = aws_ecs_cluster.gy_ap_pdp_ecs.arn
}

output "service_connect_namespace_arn" {
  value = aws_service_discovery_private_dns_namespace.gy_local.arn
}