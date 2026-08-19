terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 4.0"
    }
  }
}

provider "aws" {
  region = "us-east-1" # 请根据实际情况修改区域
}


resource "aws_elasticache_subnet_group" "gy_ap_pdp_redis_oss" {
  name       = "gy-ap-pdp-redis-oss"
  description = "Subnet group for gy-ap-pdp Redis cluster"
  subnet_ids = [
    "subnet-07270e4dbd2c16d28", # us-east-1a
    "subnet-08617c6f3be92b359"  # us-east-1b
  ]
  
  # 根据您的需求，这里没有添加任何标签
}

resource "aws_elasticache_replication_group" "gy_ap_pdp_redis_oss" {
  replication_group_id          = "gy-ap-pdp-redis-oss"
  description = "Redis cluster for gy-ap-pdp-redis-oss"
  engine                        = "redis"
  engine_version                = "6.2"
  parameter_group_name          = "default.redis6.x"
  node_type                     = "cache.c7gn.large"
  port                          = 6379
  subnet_group_name             = "gy-ap-pdp-redis-oss"
  security_group_ids            = ["sg-0aba7e7bbd7066175"]
  
  # 集群配置
  automatic_failover_enabled    = true
  multi_az_enabled              = true
  # 副本与可用区配置
  num_cache_clusters           = 2  # 1主1从
  preferred_cache_cluster_azs  = ["us-east-1a", "us-east-1b"] # 显式指定AZ分布

  # 集群配置（新方式）
  #num_node_groups               = 1  # 分区数量
  #replicas_per_node_group       = 2  # 每个分区的副本数
  # 加密相关配置
  at_rest_encryption_enabled = true  # 启用静态加密
  #kms_key_id                = "alias/aws/elasticache"  # 使用默认KMS密钥或指定您的CMK ARN
  
  # 认证配置
  transit_encryption_enabled    = true
  auth_token                    = var.redis_token
  
  # 网络配置
  #network_type                  = "IPV4"
  
  # 集群模式
  #cluster_mode {
  #  num_node_groups         = 3
  #  replicas_per_node_group = 2
  #}
  
  # 维护和备份配置
  maintenance_window            = "sun:05:00-sun:06:00"
  snapshot_window               = "09:00-10:00"
  snapshot_retention_limit      = 7
  
  #tags = {
  #  Name        = "gy-ap-pdp-test"
  #  Environment = "test"
  #  Application = "pdp"
  #}
}