package com.showme.user.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MySQLContainer;

/**
 * 운영과 같은 MySQL 8.4 에서 Flyway 마이그레이션 → ddl-auto=validate 까지 거친 실제 컨텍스트로 테스트한다.
 */
@SpringBootTest(properties = {
        "jwt.secret=integration-test-secret-key-must-be-32-bytes!!",
        "storage.local.dir=${java.io.tmpdir}/showme-test-uploads",
        "spring.profiles.active=test"
})
public abstract class IntegrationTestSupport {

    // @Container 는 테스트 클래스마다 컨테이너를 내리는데 Spring 은 컨텍스트를 캐시해 재사용한다.
    // 그러면 다음 클래스가 사라진 포트로 접속하므로, JVM 당 한 번만 띄우는 싱글턴으로 둔다 (종료는 Ryuk 가 처리)
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_unicode_ci");

    static {
        MYSQL.start();
    }
}
