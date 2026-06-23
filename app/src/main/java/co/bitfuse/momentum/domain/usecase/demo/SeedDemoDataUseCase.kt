package co.bitfuse.momentum.domain.usecase.demo

import co.bitfuse.momentum.data.repository.DemoDataSeeder
import javax.inject.Inject

class SeedDemoDataUseCase @Inject constructor(
    private val seeder: DemoDataSeeder,
) {
    suspend operator fun invoke() {
        seeder.seedAll()
    }
}
