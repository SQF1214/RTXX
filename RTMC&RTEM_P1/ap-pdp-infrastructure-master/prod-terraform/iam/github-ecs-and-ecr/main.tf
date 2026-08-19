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

resource "aws_iam_role" "gy-ap-pdp-github-actions-role" {
  name               = "gy-ap-pdp-github-actions-role"  # 可根据需要自定义角色名称
  path               = "/service-role/"  # 指定角色路径
  assume_role_policy = file("github-actions-role.json")
  
}

resource "aws_iam_policy" "gy-ap-pdp-github-actions-ecs-policy" {
  name        = "gy-ap-pdp-github-actions-ecs-policy"
  path        = "/service-role/"
  policy      = file("github-actions-ecs-policy.json")
}

resource "aws_iam_policy" "gy-ap-pdp-github-actions-policy" {
  name        = "gy-ap-pdp-github-actions-policy"
  path        = "/service-role/"
  policy      = file("github-actions-policy.json")
}

resource "aws_iam_role_policy_attachment" "gy-ap-pdp-github-ecs-attach" {
  role       = aws_iam_role.gy-ap-pdp-github-actions-role.name
  policy_arn = aws_iam_policy.gy-ap-pdp-github-actions-ecs-policy.arn
}

resource "aws_iam_role_policy_attachment" "gy-ap-pdp-github-ecr-attach" {
  role       = aws_iam_role.gy-ap-pdp-github-actions-role.name
  policy_arn = aws_iam_policy.gy-ap-pdp-github-actions-policy.arn
}

