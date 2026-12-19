package br.com.traduzai.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SettingsServiceTest {

    private final AppSettingRepository repository = mock(AppSettingRepository.class);
    private final SettingsService service = new SettingsService(repository);

    @Test
    void usaAMetaGravada() {
        when(repository.findById("daily_goal")).thenReturn(Optional.of(new AppSetting("daily_goal", "8")));
        assertThat(service.dailyGoal()).isEqualTo(8);
    }

    @Test
    void voltaParaCincoQuandoNaoHaValorOuEleEInvalido() {
        when(repository.findById("daily_goal")).thenReturn(Optional.empty());
        assertThat(service.dailyGoal()).isEqualTo(5);

        when(repository.findById("daily_goal")).thenReturn(Optional.of(new AppSetting("daily_goal", "abc")));
        assertThat(service.dailyGoal()).isEqualTo(5);

        when(repository.findById("daily_goal")).thenReturn(Optional.of(new AppSetting("daily_goal", "99")));
        assertThat(service.dailyGoal()).isEqualTo(5);
    }

    @Test
    void gravaANovaMeta() {
        when(repository.findById("daily_goal")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.update(new UpdateSettingsRequest(12)).dailyGoal()).isEqualTo(12);

        ArgumentCaptor<AppSetting> saved = ArgumentCaptor.forClass(AppSetting.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getValue()).isEqualTo("12");
    }
}
