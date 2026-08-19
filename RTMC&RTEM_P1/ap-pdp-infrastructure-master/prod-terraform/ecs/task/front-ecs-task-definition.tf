
# 从 JSON 文件读取任务定义并替换镜像变量
locals {
  front_task_definition = jsondecode(file("${path.module}/.aws/front-ecs-task-definition.json"))
  front_container_defs = jsonencode([
    for container in local.front_task_definition.containerDefinitions : merge(
      container,
      { image = var.front_container_image }
    )
  ])
}

# 创建 ECS 任务定义
resource "aws_ecs_task_definition" "front" {
  family                   = local.front_task_definition.family
  container_definitions    = local.front_container_defs
  task_role_arn            = local.front_task_definition.taskRoleArn
  execution_role_arn       = local.front_task_definition.executionRoleArn
  network_mode             = local.front_task_definition.networkMode
  requires_compatibilities = local.front_task_definition.requiresCompatibilities
  cpu                      = local.front_task_definition.cpu
  memory                   = local.front_task_definition.memory

  runtime_platform {
    cpu_architecture       = local.front_task_definition.runtimePlatform.cpuArchitecture
    operating_system_family = local.front_task_definition.runtimePlatform.operatingSystemFamily
  }
}

# 定义容器镜像变量
variable "front_container_image" {
  description = "Container image URL"
  type        = string
  default     = "nginx:alpine"
}

# 输出任务定义 ARN
#output "task_definition_arn" {
#  value = aws_ecs_task_definition.front.arn
#}