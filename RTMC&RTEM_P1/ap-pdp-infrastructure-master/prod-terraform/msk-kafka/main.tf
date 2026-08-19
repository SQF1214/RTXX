terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 4.0"
    }
  }
}

provider "aws" {
  region = "us-east-1"  # 替换为您需要的AWS区域
}

resource "aws_kms_key" "msk_scram_kms_key" {
  description             = "KMS key for MSK SCRAM secret encryption"
  enable_key_rotation     = true
  deletion_window_in_days = 7
}

resource "aws_kms_alias" "msk_scram_kms_alias" {
  name          = "alias/msk-scram-key"  # 自定义别名
  target_key_id = aws_kms_key.msk_scram_kms_key.key_id
}

variable "kafka_credentials" {
  type = object({
    username = string
    password = string
  })
  sensitive = true
}

resource "aws_secretsmanager_secret" "AmazonMSK_SCRAM_GY_AP_PDP_KAFKA_SM" {
  name        = "AmazonMSK_SCRAM_GY_AP_PDP_KAFKA_SM"  # 替换为您想要的密钥名称
  description = "Kafka admin credentials for production environment"
  kms_key_id  = aws_kms_key.msk_scram_kms_key.arn  # 关键！必须使用自定义 KMS 密钥  
  # 对于其他类型的密钥，不需要指定特定的类型参数
}

resource "aws_secretsmanager_secret_version" "AmazonMSK_SCRAM_GY_AP_PDP_KAFKA_SM_VERSION" {
  secret_id     = aws_secretsmanager_secret.AmazonMSK_SCRAM_GY_AP_PDP_KAFKA_SM.id
  secret_string = jsonencode(var.kafka_credentials)
}
resource "aws_msk_configuration" "msk_config_3" {
  name              = "msk-config-3"
  kafka_versions    = ["2.8.1"] # 根据您的Kafka版本修改
  description       = "Custom MSK configuration with optimized parameters"

  server_properties = <<PROPERTIES
auto.create.topics.enable=true
default.replication.factor=2
min.insync.replicas=2
num.io.threads=8
num.network.threads=5
num.partitions=1
num.replica.fetchers=2
replica.lag.time.max.ms=30000
socket.receive.buffer.bytes=102400
socket.request.max.bytes=104857600
socket.send.buffer.bytes=102400
unclean.leader.election.enable=true
PROPERTIES
}

# 输出配置ARN以便后续使用
output "msk_configuration_arn" {
  value = aws_msk_configuration.msk_config_3.arn
}

resource "aws_msk_cluster" "gy_ap_pdp_kafka_msk" {
  cluster_name           = "gy-ap-pdp-kafka-msk"
  kafka_version          = "2.8.1"
  number_of_broker_nodes = 2

  broker_node_group_info {
    instance_type   = "kafka.m5.large"
    client_subnets  = [
      "subnet-09787a3605846b7a3",
      "subnet-02e619c7b5365c9f7"
    ]
    security_groups = ["sg-012d4c7ce808b53ce"]

    storage_info {
      ebs_storage_info {
        volume_size = 500
      }
    }
  }

  client_authentication {
    sasl {
      scram = true
    }
  }

  encryption_info {
    encryption_in_transit {
      client_broker = "TLS"
      in_cluster    = true
    }
    #encryption_at_rest_kms_key_arn = "alias/aws/kafka" # AWS托管密钥
  }

  configuration_info {
    arn      = aws_msk_configuration.msk_config_3.arn
    revision = aws_msk_configuration.msk_config_3.latest_revision
  }

  open_monitoring {
    prometheus {
      jmx_exporter {
        enabled_in_broker = false
      }
      node_exporter {
        enabled_in_broker = false
      }
    }
  }

  logging_info {
    broker_logs {
      cloudwatch_logs {
        enabled   = false
      }
      firehose {
        enabled   = false
      }
      s3 {
        enabled   = false
      }
    }
  }
}


resource "aws_msk_scram_secret_association" "AmazonMSK_SCRAM_GY_AP_PDP_KAFKA_SM" {
  cluster_arn     = aws_msk_cluster.gy_ap_pdp_kafka_msk.arn
  secret_arn_list = [aws_secretsmanager_secret.AmazonMSK_SCRAM_GY_AP_PDP_KAFKA_SM.arn]
}

