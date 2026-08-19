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

# 1. 首先正确定义ECR仓库资源（之前缺失的部分）
resource "aws_ecr_repository" "gy_ecr_access" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/access" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_alarm" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/alarm" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_device" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/device" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_gateway" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/gateway" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_oauth" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/oauth" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_system" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/system" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_front" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/front" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_nginx" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/nginx" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_emqx" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/emqx" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_elasticsearch" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/elasticsearch" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_grafana" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/grafana" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_influxdb" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/influxdb" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_nacos-server" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/nacos-server" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_seata-server" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/seata-server" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_repository" "gy_ecr_alpine-oraclejre8" { # 这里名称改为example，您可以根据需要修改
  name                 = "gy-ap-pdp/alpine-oraclejre8" # 设置您想要的仓库名称
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

# 3. 输出定义（现在可以正确引用已定义的资源）
#output "ecr_repository_url" {
#  description = "ECR仓库URL"
#  value       = aws_ecr_repository.gy_ecr_test.repository_url
#}

#output "ecr_repository_arn" {
#  description = "ECR仓库ARN"
#  value       = aws_ecr_repository.gy_ecr_test.arn
#}