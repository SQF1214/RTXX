
Terform upload address: https://github.com/goodyear/ap-pdp-infrastructure/tree/master/prod-terraform

Note: The files on GitHub are production created resource files that contain state files. You may need to delete the terraform.tfstate file

Operation Method:

1. Enter the corresponding directory and perform the create resource operation. Taking creating an ECR resource as an example

cd ./ec2
#Initialization
terraform init 

#Simulate execution
terraform plan    

#If there are no errors in the previous step, you can start the installation operation
terraform apply  
 
2. Other operations
#Destruction and deletion of resources
terraform destroy  
