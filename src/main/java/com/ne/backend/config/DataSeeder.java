package com.ne.backend.config;

import com.ne.backend.entity.Tariff;
import com.ne.backend.entity.User;
import com.ne.backend.enums.*;
import com.ne.backend.repository.TariffRepository;
import com.ne.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TariffRepository tariffRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment env;

    @Override
    public void run(String... args) {
        log.info("Running data seeder...");
        seedUsers();
        seedTariffs();
        log.info("Data seeding completed.");
    }

    private void seedUsers() {
        if (userRepository.count() > 0) {
            log.info("Users already exist. Skipping.");
            return;
        }

        String adminEmail = env.getProperty("admin.email", "admin@wasac.rw");
        String adminPass  = env.getProperty("admin.password", "Admin@1234");

        List<User> users = List.of(
            User.builder()
                .fullNames("System Admin")
                .email(adminEmail)
                .countryCode("+250")
                .phoneNumber("700000001")
                .password(passwordEncoder.encode(adminPass))
                .role(Role.ROLE_ADMIN)
                .status(UserStatus.ACTIVE)
                .build(),
            User.builder()
                .fullNames("Meter Operator")
                .email("wigothehacker@gmail.com")
                .countryCode("+250")
                .phoneNumber("700000002")
                .password(passwordEncoder.encode("Operator@1234"))
                .role(Role.ROLE_OPERATOR)
                .status(UserStatus.ACTIVE)
                .build(),
            User.builder()
                .fullNames("Finance Officer")
                .email("wigohacker@gmail.com")
                .countryCode("+250")
                .phoneNumber("700000003")
                .password(passwordEncoder.encode("Finance@1234"))
                .role(Role.ROLE_FINANCE)
                .status(UserStatus.ACTIVE)
                .build(),
            User.builder()
                .fullNames("John Customer")
                .email("hexoti5681@5nek.com")
                .countryCode("+250")
                .phoneNumber("700000004")
                .password(passwordEncoder.encode("Customer@1234"))
                .role(Role.ROLE_CUSTOMER)
                .status(UserStatus.ACTIVE)
                .build()

            
        );

        userRepository.saveAll(users);
        log.info("Default users seeded.");
    }

    private void seedTariffs() {
        if (tariffRepository.count() > 0) {
            log.info("Tariffs already exist. Skipping.");
            return;
        }

        List<Tariff> tariffs = List.of(
            Tariff.builder()
                .name("Water Standard Tariff 2025")
                .meterType(MeterType.WATER)
                .tariffType(TariffType.FLAT)
                .ratePerUnit(500.0)          // 500 FRW per m³
                .fixedCharge(2000.0)         // 2000 FRW monthly service charge
                .vatPercentage(18.0)         // 18% VAT
                .latePaymentPenalty(1000.0)  // 1000 FRW late payment penalty
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .active(true)
                .build(),
            Tariff.builder()
                .name("Electricity Standard Tariff 2025")
                .meterType(MeterType.ELECTRICITY)
                .tariffType(TariffType.FLAT)
                .ratePerUnit(200.0)          // 200 FRW per kWh
                .fixedCharge(3000.0)         // 3000 FRW monthly service charge
                .vatPercentage(18.0)
                .latePaymentPenalty(2000.0)
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .active(true)
                .build()
        );

        tariffRepository.saveAll(tariffs);
        log.info("Default tariffs seeded (Water + Electricity).");
    }
}
