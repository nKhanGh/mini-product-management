#!/bin/sh
set -eu

create_queue_with_dlq() {
  queue_name="$1"
  dlq_name="${queue_name}-dlq"

  awslocal sqs create-queue \
    --queue-name "$dlq_name" \
    --region ap-southeast-1 >/dev/null

  dlq_url=$(awslocal sqs get-queue-url \
    --queue-name "$dlq_name" \
    --region ap-southeast-1 \
    --query QueueUrl \
    --output text)

  dlq_arn=$(awslocal sqs get-queue-attributes \
    --queue-url "$dlq_url" \
    --attribute-names QueueArn \
    --region ap-southeast-1 \
    --query Attributes.QueueArn \
    --output text)

  redrive_attributes=$(printf \
    '{"RedrivePolicy":"{\\"deadLetterTargetArn\\":\\"%s\\",\\"maxReceiveCount\\":\\"5\\"}"}' \
    "$dlq_arn")

  awslocal sqs create-queue \
    --queue-name "$queue_name" \
    --region ap-southeast-1 \
    --attributes "$redrive_attributes" >/dev/null
}

create_queue_with_dlq cart-add-events
create_queue_with_dlq cart-remove-events
create_queue_with_dlq stock-reservation-results
