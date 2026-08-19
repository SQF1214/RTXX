terraform {
  backend "s3" {
    bucket = "gy-ap-pdp-infrastructure"
    key    = "terraform/terraform.tfstate"
    region = "us-east-1"
    assume_role = {
      role_arn = "arn:aws:iam::467410558629:role/gy-ap-pdp-terraform-role"
    }
  }
}
