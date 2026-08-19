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

resource "aws_db_subnet_group" "gy_ap_pdp_mysql" {
  name       = "gy-ap-pdp-mysql"
  subnet_ids = ["subnet-0381949ced519b511", "subnet-06fb3198af1e2800b"]  # 请替换为您的实际子网ID
  
  #tags = {
  #  Name = "gy-ap-pdp-mysql-test"
  #}
}

resource "aws_db_instance" "gy_ap_pdp_mysql" {
  identifier           = "gy-ap-pdp-mysql"
  engine               = "mysql"
  engine_version       = "8.0.41"
  instance_class       = "db.m5.xlarge"
  allocated_storage    = 300
  storage_type         = "gp3"  

  username             = var.db_username
  password             = var.db_password
  
  db_subnet_group_name = aws_db_subnet_group.gy_ap_pdp_mysql.name
  vpc_security_group_ids = ["sg-018f30bf8c377c2ac"]
  
  availability_zone    = "us-east-1a"
  multi_az             = false      # 禁用多可用区
  publicly_accessible  = false
  
  deletion_protection    = false      # 不启用删除保护
  skip_final_snapshot    = true       # 删除时不创建最终快照
  
  performance_insights_enabled = true
  monitoring_interval          = 0  # 禁用增强监控
  
  # 使用默认KMS密钥
  storage_encrypted     = true
  #kms_key_id            = "alias/aws/rds"
  
  # 开发/测试模板相关配置
  backup_retention_period = 7
  backup_window          = "03:00-04:00"
  maintenance_window     = "sun:04:00-sun:05:00"
  
  apply_immediately     = true
}

