#!/bin/sh
set -eu

awslocal sqs create-queue --queue-name cart-add-events
awslocal sqs create-queue --queue-name cart-remove-events
