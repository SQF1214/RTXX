
# 从 JSON 文件读取任务定义并替换镜像变量
locals {
  elasticsearch_task_definition = jsondecode(file("${path.module}/.aws/elasticsearch-ecs-task-definition.json"))
  elasticsearch_container_defs = jsonencode([
    for container in local.elasticsearch_task_definition.containerDefinitions : merge(
      container,
      { image = var.elasticsearch_container_image }
    )
  ])
}

# 创建 ECS 任务定义
resource "aws_ecs_task_definition" "elasticsearch" {
  family                   = local.elasticsearch_task_definition.family
  container_definitions    = local.elasticsearch_container_defs
  task_role_arn            = local.elasticsearch_task_definition.taskRoleArn
  execution_role_arn       = local.elasticsearch_task_definition.executionRoleArn
  network_mode             = local.elasticsearch_task_definition.networkMode
  requires_compatibilities = local.elasticsearch_task_definition.requiresCompatibilities
  cpu                      = local.elasticsearch_task_definition.cpu
  memory                   = local.elasticsearch_task_definition.memory

  runtime_platform {
    cpu_architecture       = local.elasticsearch_task_definition.runtimePlatform.cpuArchitecture
    operating_system_family = local.elasticsearch_task_definition.runtimePlatform.operatingSystemFamily
  }

  volume {
    name = "elasticsearch-v-data"
    efs_volume_configuration {
      file_system_id = "fs-0e47dfa9b13de3349"
      root_directory = "/es/data"
    }
  }

  volume {
    name = "elasticsearch-v-plugins"
    efs_volume_configuration {
      file_system_id = "fs-0e47dfa9b13de3349"
      root_directory = "/es/plugins"
    }
  }

}

# 定义容器镜像变量
variable "elasticsearch_container_image" {
  description = "Container image URL"
  type        = string
  default     = "417518835493.dkr.ecr.us-east-1.amazonaws.com/gy-ap-pdp/elasticsearch:dev-7.17.28"
}

# 输出任务定义 ARN
#output "task_definition_arn" {
#  value = aws_ecs_task_definition.front.arn
#}