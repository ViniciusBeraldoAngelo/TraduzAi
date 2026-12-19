package br.com.traduzai.settings;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {

    static final String DAILY_GOAL = "daily_goal";
    static final int DEFAULT_DAILY_GOAL = 5;

    private final AppSettingRepository repository;

    public SettingsService(AppSettingRepository repository) {
        this.repository = repository;
    }

    /** Meta de parágrafos por dia (1 a 30). */
    @Transactional(readOnly = true)
    public int dailyGoal() {
        return repository.findById(DAILY_GOAL)
                .map(AppSetting::getValue)
                .map(SettingsService::parseGoal)
                .orElse(DEFAULT_DAILY_GOAL);
    }

    @Transactional
    public SettingsResponse update(UpdateSettingsRequest request) {
        AppSetting setting = repository.findById(DAILY_GOAL)
                .orElseGet(() -> new AppSetting(DAILY_GOAL, String.valueOf(DEFAULT_DAILY_GOAL)));
        setting.setValue(String.valueOf(request.dailyGoal()));
        repository.save(setting);
        return new SettingsResponse(request.dailyGoal());
    }

    @Transactional(readOnly = true)
    public SettingsResponse current() {
        return new SettingsResponse(dailyGoal());
    }

    private static int parseGoal(String value) {
        try {
            int goal = Integer.parseInt(value.strip());
            return goal >= 1 && goal <= 30 ? goal : DEFAULT_DAILY_GOAL;
        } catch (NumberFormatException ex) {
            return DEFAULT_DAILY_GOAL;
        }
    }
}
