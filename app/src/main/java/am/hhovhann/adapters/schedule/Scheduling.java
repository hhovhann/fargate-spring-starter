package am.hhovhann.adapters.schedule;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * One thread for each run of the worker. Spring's default runs them one after another on a single
 * thread, so a payment system that hangs would hold up the payments to Opera.
 */
@Configuration
class Scheduling {

  @Bean
  ThreadPoolTaskScheduler taskScheduler() {
    ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
    scheduler.setPoolSize(2);
    scheduler.setThreadNamePrefix("worker-");
    return scheduler;
  }
}
