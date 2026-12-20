# Plans everything with a simulated AWS: no login, nothing is created, nothing is paid.
mock_provider "aws" {
  mock_data "aws_availability_zones" {
    defaults = { names = ["eu-central-1a", "eu-central-1b"] }
  }
  mock_data "aws_caller_identity" {
    defaults = { account_id = "123456789012" }
  }
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{}" }
  }
}

variables {
  github_repo        = "owner/repo"
  domain             = "payments.example.com"
  payment_system_url = "https://pay.example.com"
  opera = {
    ohip_url          = "wss://cloud.example.com/subscriptions"
    ohip_chain        = "DEMO"
    ohip_payments_url = "https://cloud.example.com"
    ows_payments_url  = "https://hotel.example.com/ows"
    ows_kiosk         = "KIOSK-1"
  }
}

run "what_would_be_created" {
  command = plan

  assert {
    condition     = aws_lb_listener.https.protocol == "HTTPS" && strcontains(aws_lb_listener.https.ssl_policy, "TLS13")
    error_message = "The app must be reached over modern HTTPS"
  }
  assert {
    condition     = aws_lb_listener.http.default_action[0].type == "redirect"
    error_message = "Plain HTTP must only send the caller on to HTTPS"
  }
  assert {
    condition     = !aws_db_instance.this.publicly_accessible && aws_db_instance.this.storage_encrypted
    error_message = "The database must be closed to the internet and encrypted"
  }
  assert {
    condition     = alltrue([for rule in aws_security_group.db.ingress : rule.cidr_blocks == null ? true : length(rule.cidr_blocks) == 0])
    error_message = "Only the app may reach the database, not a range of addresses"
  }
  assert {
    condition     = aws_ecs_service.app.deployment_circuit_breaker[0].rollback
    error_message = "An unhealthy release must go back by itself"
  }
  assert {
    condition     = aws_appautoscaling_target.app.min_capacity == 2 && aws_appautoscaling_target.app.max_capacity == 6
    error_message = "docs/aws.md says 2 to 6 copies"
  }
}
