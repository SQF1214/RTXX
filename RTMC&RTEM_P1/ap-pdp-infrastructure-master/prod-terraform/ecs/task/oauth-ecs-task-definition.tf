
# 从 JSON 文件读取任务定义并替换镜像变量
locals {
  oauth_task_definition = jsondecode(file("${path.module}/.aws/oauth-ecs-task-definition.json"))
  oauth_container_defs = jsonencode([
    for container in local.oauth_task_definition.containerDefinitions : merge(
      container,
      { image = var.oauth_container_image }
    )
  ])
}

# 创建 ECS 任务定义
resource "aws_ecs_task_definition" "oauth" {
  family                   = local.oauth_task_definition.family
  container_definitions    = local.oauth_container_defs
  task_role_arn            = local.oauth_task_definition.taskRoleArn
  execution_role_arn       = local.oauth_task_definition.executionRoleArn
  network_mode             = local.oauth_task_definition.networkMode
  requires_compatibilities = local.oauth_task_definition.requiresCompatibilities
  cpu                      = local.oauth_task_definition.cpu
  memory                   = local.oauth_task_definition.memory

  runtime_platform {
    cpu_architecture       = local.oauth_task_definition.runtimePlatform.cpuArchitecture
    operating_system_family = local.oauth_task_definition.runtimePlatform.operatingSystemFamily
  }
}

# 定义容器镜像变量
variable "oauth_container_image" {
  description = "Container image URL"
  type        = string
  default     = "417518835493.dkr.ecr.us-east-1.amazonaws.com/gy-ap-pdp/oauth:latest"
}

# 输出任务定义 ARN
#output "task_definition_arn" {
#  value = aws_ecs_task_definition.oauth.arn
#}