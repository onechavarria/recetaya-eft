#!/usr/bin/env bash
set -euo pipefail
: "${AWS_REGION:?}" "${S3_BUCKET:?}" "${LAMBDA_ROLE_ARN:?}"
QUEUE_NAME=recetaya-eft-eventos
FUNCTION=recetaya-eft-comprobante
JAR=${1:?Indica el JAR de Lambda}
test -f "$JAR"
export AWS_DEFAULT_REGION="$AWS_REGION" AWS_PAGER=""
# Validar credenciales temporales de AWS Academy.
aws sts get-caller-identity
if ! aws s3api head-bucket --bucket "$S3_BUCKET" 2>/dev/null; then
  if [[ "$AWS_REGION" == us-east-1 ]]; then
    aws s3api create-bucket --bucket "$S3_BUCKET"
  else
    aws s3api create-bucket --bucket "$S3_BUCKET" --create-bucket-configuration LocationConstraint="$AWS_REGION"
  fi
fi
aws s3api put-public-access-block --bucket "$S3_BUCKET" --public-access-block-configuration BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true
url=$(aws sqs create-queue --queue-name "$QUEUE_NAME" --attributes VisibilityTimeout=180 --query QueueUrl --output text)
arn=$(aws sqs get-queue-attributes --queue-url "$url" --attribute-names QueueArn --query Attributes.QueueArn --output text)
if aws lambda get-function --function-name "$FUNCTION" >/dev/null 2>&1; then
  aws lambda wait function-updated --function-name "$FUNCTION"
  aws lambda update-function-code --function-name "$FUNCTION" --zip-file "fileb://$JAR" >/dev/null
  aws lambda wait function-updated --function-name "$FUNCTION"
  aws lambda update-function-configuration --function-name "$FUNCTION" --role "$LAMBDA_ROLE_ARN" --runtime java21 --handler cl.recetaya.lambda.RecetaHandler::handleRequest --memory-size 512 --timeout 30 --environment "Variables={BUCKET=$S3_BUCKET}" >/dev/null
  aws lambda wait function-updated --function-name "$FUNCTION"
else
  aws lambda create-function --function-name "$FUNCTION" --runtime java21 --role "$LAMBDA_ROLE_ARN" --handler cl.recetaya.lambda.RecetaHandler::handleRequest --zip-file "fileb://$JAR" --memory-size 512 --timeout 30 --environment "Variables={BUCKET=$S3_BUCKET}" >/dev/null
  aws lambda wait function-active --function-name "$FUNCTION"
fi
mapping=$(aws lambda list-event-source-mappings --function-name "$FUNCTION" --event-source-arn "$arn" --query 'EventSourceMappings[0].UUID' --output text)
if [[ "$mapping" == None ]]; then
  mapping=$(aws lambda create-event-source-mapping --function-name "$FUNCTION" --event-source-arn "$arn" --batch-size 1 --enabled --query UUID --output text)
else
  aws lambda update-event-source-mapping --uuid "$mapping" --batch-size 1 --enabled >/dev/null
fi
for i in {1..30}; do
  state=$(aws lambda get-event-source-mapping --uuid "$mapping" --query State --output text)
  if [[ "$state" == Enabled ]]; then
    echo "QUEUE_URL=$url" | tee -a "${GITHUB_ENV:-/dev/null}"
    exit 0
  fi
  sleep 5
done
echo "No se activó el consumidor SQS" >&2
exit 1
