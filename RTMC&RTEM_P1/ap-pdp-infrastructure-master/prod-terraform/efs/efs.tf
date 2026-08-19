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

resource "aws_efs_file_system" "gy_ap_pdp_all_efs" {
  creation_token   = "gy-ap-pdp-all-efs"
  performance_mode = "generalPurpose"  # 增强型性能模式
  throughput_mode  = "elastic"         # 弹性吞吐量

  # 加密设置
  encrypted = true
  availability_zone_name = "us-east-1a"  # 单区EFS需要指定AZ

  tags = {
    Name = "gy-ap-pdp-all-efs"
  }
}

# 单独配置备份策略
resource "aws_efs_backup_policy" "efs_backup_policy" {
  file_system_id = aws_efs_file_system.gy_ap_pdp_all_efs.id

  backup_policy {
    status = "ENABLED"
  }
}

resource "aws_efs_mount_target" "efs_mount" {
  file_system_id  = aws_efs_file_system.gy_ap_pdp_all_efs.id
  subnet_id       = "subnet-0f200b1e8a4a8af7e"  # 指定的子网
  security_groups = ["sg-0f9726e869f6564cc"]    # 指定的安全组

  # 指定可用区
  #availability_zone_name = "us-east-1a"
}

# 可选：输出 EFS ID 和 DNS 名称
output "efs_id" {
  value = aws_efs_file_system.gy_ap_pdp_all_efs.id
}

output "efs_dns_name" {
  value = aws_efs_file_system.gy_ap_pdp_all_efs.dns_name
}