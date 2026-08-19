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

resource "aws_iam_role" "gy-ap-pdp-ecs-task-role-1" {
  name               = "gy-ap-pdp-ecs-task-role-1"  # 可根据需要自定义角色名称
  path               = "/service-role/"  # 指定角色路径
  assume_role_policy = file("gy-ap-pdp-ecs-task-role-1.json")
  
}

resource "aws_iam_policy" "gy-ap-pdp-ecs-task-execution-policy-1" {
  name        = "gy-ap-pdp-ecs-task-execution-policy-1"
  path        = "/service-role/"
  policy      = file("gy-ap-pdp-ecs-task-execution-policy-1.json")
}

resource "aws_iam_role" "gy-ap-pdp-ecs-task-execution-role-1" {
  name               = "gy-ap-pdp-ecs-task-execution-role-1"  # 可根据需要自定义角色名称
  path               = "/service-role/"  # 指定角色路径
  assume_role_policy = file("gy-ap-pdp-ecs-task-execution-role-1.json")
  
}

resource "aws_iam_role_policy_attachment" "gy-ap-pdp-ecs-task-execution-attach" {
  role       = aws_iam_role.gy-ap-pdp-ecs-task-execution-role-1.name
  policy_arn = aws_iam_policy.gy-ap-pdp-ecs-task-execution-policy-1.arn
}


resource "aws_iam_policy" "gy-ap-pdp-ecs-s3-task-policy-1" {
  name        = "gy-ap-pdp-ecs-s3-task-policy-1"
  path        = "/service-role/"
  policy      = file("gy-ap-pdp-ecs-s3-task-policy-1.json")
}

resource "aws_iam_role_policy_attachment" "gy-ap-pdp-ecs-s3-task-attach" {
  role       = aws_iam_role.gy-ap-pdp-ecs-task-role-1.name
  policy_arn = aws_iam_policy.gy-ap-pdp-ecs-s3-task-policy-1.arn
}

