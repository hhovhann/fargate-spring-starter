#!/usr/bin/env bash
# Makes a bad change on a copy of the project and shows which check stops it. The project itself is not touched.
# Usage: scripts/bad-change.sh [name]...   (default: sql-injection key open-endpoint, or "all" for every one)
set -euo pipefail
cd "$(dirname "$0")/.."
project=$PWD
code=app/src/main/java/am/hhovhann/adapters
DEMO="sql-injection key open-endpoint"
MORE="long-method old-library loose-workflow broken-terraform open-database old-image wrong-setting silent-alarm open-http unplanned-change forgotten-setting unchecked-database card-number long-last-four lost-approval lost-order lost-login old-exception broken-tool"
failed=0
work=$(mktemp -d)
trap 'rm -rf "$work" 2>/dev/null || true' EXIT

replace() { # file, old text, new text
  grep -qF -- "$2" "$1" || { echo "cannot make the bad change: '$2' is not in $1"; exit 2; }
  OLD=$2 NEW=$3 perl -0pi -e 's/\Q$ENV{OLD}\E/$ENV{NEW}/' "$1"
}

# A new endpoint. Its body is the first argument.
endpoint() {
  cat >"$code/web/ExportController.java" <<EOF
package am.hhovhann.adapters.web;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ExportController {

  private final JdbcClient jdbc;

  ExportController(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/api/export")
  List<String> export(@RequestParam(defaultValue = "DEMO1") String hotel) {
$1
  }
}
EOF
}

# Each one: what somebody did, the check that has to stop it (the last one named), and the words that prove the reason.
change() {
  case $1 in
    sql-injection)
      what="puts text from outside into an SQL query" check=security proof=tainted-sql-string
      endpoint "    String sql = \"select transaction_id from payment where hotel = '\" + hotel + \"'\";
    return jdbc.sql(sql).query(String.class).list();" ;;
    key)
      what="leaves a cloud key in the settings" check=security proof=aws-access-token
      # In two parts, or the search for keys would stop this script as well.
      printf '\naws:\n  access-key: %s%s\n' AKIA Q3XJ7TZ5WMB4KDNP >>app/src/main/resources/application.yml ;;
    open-endpoint)
      what="adds an endpoint and opens it to everybody" check=tests proof=everyEndpointTheAppHasNeedsAKey
      endpoint '    return jdbc.sql("select transaction_id from payment where hotel = :hotel")
        .param("hotel", hotel)
        .query(String.class)
        .list();'
      replace "$code/security/ApiSecurity.java" '    rules.anyRequest()' \
        '    rules.requestMatchers("/api/export").permitAll();
    rules.anyRequest()' ;;
    long-method)
      what="writes a method with 40 lines" check=build proof=MethodLength
      replace "$code/web/PaymentController.java" '    forwarding.receive(payment);' \
        "$(for i in $(seq 36); do echo "    String step$i = \"$i\";"; done)
    forwarding.receive(payment);" ;;
    old-library)
      what="adds an old library with a known hole" check=security proof=log4j-core
      replace app/pom.xml '  <dependencies>' '  <dependencies>
    <dependency><groupId>org.apache.logging.log4j</groupId><artifactId>log4j-core</artifactId><version>2.14.1</version></dependency>' ;;
    loose-workflow)
      what="uses a GitHub action without a fixed version" check=security proof=unpinned-uses
      perl -pi -e 's/(actions\/checkout)@\S+/$1\@main/' .github/workflows/pipeline.yml ;;
    broken-terraform)
      what="writes a setting that does not exist" check=infrastructure proof='Unsupported argument'
      replace infra/main.tf '  storage_encrypted           = true' '  storage_is_encrypted        = true' ;;
    open-database)
      what="opens the database to the internet" check=infrastructure proof=AWS-0180
      replace infra/main.tf '  publicly_accessible         = false' '  publicly_accessible         = true' ;;
    old-image)
      what="builds on an old base image and leaves out its updates" check=image proof=CVE-
      perl -pi -e 's/^FROM \S+ AS runtime$/FROM eclipse-temurin:21.0.1_12-jre-jammy AS runtime/; s/apt-get upgrade -qy/true/' Dockerfile ;;
    wrong-setting)
      # Every test passes: only the real image with the real settings shows it.
      what="sends payments for Opera 5.6 to a wrong address" check="image e2e" proof='FAIL  and posted through OWS'
      replace docker-compose.yml 'fake-opera:8091/ows' 'fake-opera:8091/wrong' ;;
    silent-alarm)
      what="writes an alarm that can never ring" check=infrastructure proof='alertname: NotConnectedToOperaCloud'
      replace monitoring/alarms.yml 'max(opera_cloud_connected) == 0' 'max(opera_cloud_connected) < 0' ;;
    open-http)
      what="lets callers in without HTTPS" check=infrastructure proof='Plain HTTP must only send the caller on to HTTPS'
      perl -0pi -e 's/type = "redirect"\n    redirect \{.*?\n    \}/type = "fixed-response"\n    fixed_response {\n      content_type = "text\/plain"\n    }/s' infra/main.tf ;;
    unplanned-change)
      what="changes the infrastructure and forgets the plan that people read" check=infrastructure proof='aws-plan.txt is out of date'
      replace infra/main.tf 'retention_in_days = 7' 'retention_in_days = 14' ;;
    forgotten-setting)
      what="forgets a setting of the app on AWS" check=tests proof=everySettingTheAppNeedsIsThere
      replace infra/main.tf '      { name = "OHIP_CHAIN", value = var.opera.ohip_chain },
' '' ;;
    unchecked-database)
      what="lets the app talk to any database" check=tests proof=theCertificateOfTheDatabaseIsChecked
      replace infra/main.tf '"VERIFY_IDENTITY"' '"PREFERRED"' ;;
    card-number)
      what="lets a card number in as an approval code" check=tests proof=refusesWhatCouldBeACardNumberOrAFakeLine
      replace "${code%/adapters}/core/Card.java" '{2,10}' '{2,19}' ;;
    long-last-four)
      what="lets more than the last four digits of a card in" check=tests proof=refusesAnythingButFourDigits
      replace "${code%/adapters}/core/Card.java" '[0-9]{4}' '[0-9]{4,19}' ;;
    lost-approval)
      what="forgets to save the approval of the bank" check=tests proof=theHotelSeesTheCard
      replace "$code/database/JdbcPaymentStore.java" ': payment.card().approvalCode())' ': "LOST")' ;;
    lost-order)
      what="lets a cancellation overtake its booking" check=tests proof=aCancellationWaitsForItsBooking
      replace "$code/database/JdbcBookingStore.java" "e.state = 'PENDING')" "e.state = 'NEVER')" ;;
    lost-login)
      what="forgets the password for Opera 5.6" check=tests proof=operaTakesThePaymentOfAKioskItKnows
      replace "$code/paymentsout/OwsMessages.java" 'xml(login.password())' 'xml("")' ;;
    old-exception)
      what="keeps an exception after its end date" check=infrastructure proof=AWS-0164
      perl -pi -e 's/expired_at: \S+/expired_at: 2026-01-31/' .trivyignore.yaml ;;
    broken-tool)
      what="breaks one of the tools" check=security proof='no-such-tool'
      perl -pi -e 's/^ZIZMOR=.*/ZIZMOR=no-such-tool.invalid\/zizmor:1/' scripts/check.sh ;;
    *) echo "unknown bad change: $1"; exit 2 ;;
  esac
}

try() {
  local copy=$work/$1
  git clone -q "$project" "$copy"
  # With what is not committed yet, so a check can be tried before it is.
  git ls-files -d -z | (cd "$copy" && xargs -0 rm -f)
  git ls-files -co --exclude-standard | while read -r f; do [ ! -e "$f" ] || echo "$f"; done |
    tar -cf - -T - | tar -C "$copy" -xf -
  cd "$copy"
  change "$1"
  git add -A && git -c user.name=demo -c user.email=demo@example.invalid commit -q -m "Bad change: $1"
  echo "$1: somebody $what"
  local passed=0
  # shellcheck disable=SC2086 # several names on purpose
  APP_IMAGE=starter-app-bad scripts/check.sh $check >output 2>&1 && passed=1
  check=${check##* }
  if [ "$passed" = 1 ]; then
    echo "  NOT STOPPED by '$check'"; failed=1
  elif grep -qF -- "$proof" "target/checks/$check.log"; then
    echo "  stopped by '$check':"
    grep -hF -m 1 -- "$proof" "target/checks/$check.log" | sed 's/^[[:space:]]*/    /' | cut -c1-160
  else
    echo "  stopped by '$check', but for another reason:"; tail -n 25 "target/checks/$check.log"; failed=1
  fi
  cd "$project"
}

chosen=${*:-$DEMO}
if [ "$chosen" = all ]; then chosen="$DEMO $MORE"; fi
for one in $chosen; do try "$one"; done
docker rmi starter-app-bad >/dev/null 2>&1 || true
exit "$failed"
