package com.msk.user.scheduler;

import com.easynoks.database.cache.ReactiveRedisGeoHelper;
import com.msk.user.serviceimpl.UserProfileServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.scheduler.Schedulers;

/**
 * Scheduler to sync user locations from Redis GEO cache to PostgreSQL DB.
 * Runs every 5 seconds and performs bulk update (max 1000 per batch).
 *
 * @author Kousik Manik
 */
@Slf4j
@Component
public class UpdateUserLocationToDb {

  @Autowired
  private ReactiveRedisGeoHelper reactiveRedisGeoHelper;

  @Autowired
  private UserProfileServiceImpl usersService;

  /**
   * Fetch all user locations from Redis and update DB in bulk.
   */
  @Scheduled(cron = "0 */4 * * * *")
  public void updateRedisUserLocationToDb() {
    reactiveRedisGeoHelper.getAllUserLocations()
        .collectList()
        .filter(list -> !list.isEmpty())
        .publishOn(Schedulers.boundedElastic()) // JPA operations allowed on boundedElastic
        .subscribe(
            list -> {
              try {
                log.info("Updating {} user locations to DB...", list.size());
                usersService.updateAllUserLocations(list);
                log.info("✅ Successfully updated {} user locations", list.size());
              } catch (Exception ex) {
                log.error("❌ Failed updating user locations to DB", ex);
              }
            },
            error -> log.error("❌ Redis GEO fetch failed", error)
        );
  }

  @Scheduled(cron = "0 */1 * * * *") // every 60 seconds
  public void removeExpiredGeoUsers() {
    reactiveRedisGeoHelper.deleteRedisTtlUserLocationCache();
  }

}