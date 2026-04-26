Write-Host "TrackFlow local run helper"
Write-Host "1. Start PostgreSQL with: docker compose -f docker-compose.local.yml up -d"
Write-Host "2. Run backend with: mvn spring-boot:run -Dspring-boot.run.profiles=local"
Write-Host "3. Run bff with: mvn spring-boot:run -Dspring-boot.run.profiles=local"
Write-Host "4. Run frontend with: npm run dev"

