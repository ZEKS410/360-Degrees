package dev.threesixty;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.Locale;

public class ThreeSixtyScreen extends Screen {
	private ButtonWidget toggleButton;

	public ThreeSixtyScreen() {
		super(Text.translatable("screen.threesixty.title"));
	}

	@Override
	protected void init() {
		ThreeSixtyConfig cfg = ThreeSixtyConfig.get();
		int cx = this.width / 2;
		int y = this.height / 2 - 40;

		toggleButton = ButtonWidget.builder(toggleText(), b -> {
			cfg.enabled = !cfg.enabled;
			b.setMessage(toggleText());
		}).dimensions(cx - 100, y, 200, 20).build();
		addDrawableChild(toggleButton);

		addDrawableChild(new SpeedSlider(cx - 100, y + 28, 200, 20, cfg));
		addDrawableChild(new SmoothSlider(cx - 100, y + 56, 200, 20, cfg));

		addDrawableChild(ButtonWidget.builder(Text.translatable("screen.threesixty.done"), b -> close())
				.dimensions(cx - 100, y + 90, 200, 20).build());
	}

	private Text toggleText() {
		boolean on = ThreeSixtyConfig.get().enabled;
		return Text.translatable("screen.threesixty.enabled",
				Text.translatable(on ? "screen.threesixty.on" : "screen.threesixty.off"));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 65, 0xFFFFFF);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true; // Esc закрывает меню
	}

	@Override
	public void removed() {
		ThreeSixtyConfig.save();
	}

	// ---- Слайдеры ----

	private static class SpeedSlider extends SliderWidget {
		private final ThreeSixtyConfig cfg;

		SpeedSlider(int x, int y, int w, int h, ThreeSixtyConfig cfg) {
			super(x, y, w, h, Text.empty(),
					(cfg.speed - ThreeSixtyConfig.MIN_SPEED) / (ThreeSixtyConfig.MAX_SPEED - ThreeSixtyConfig.MIN_SPEED));
			this.cfg = cfg;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Text.translatable("screen.threesixty.speed", String.format(Locale.ROOT, "%.1f", cfg.speed)));
		}

		@Override
		protected void applyValue() {
			cfg.speed = ThreeSixtyConfig.MIN_SPEED
					+ (float) value * (ThreeSixtyConfig.MAX_SPEED - ThreeSixtyConfig.MIN_SPEED);
			cfg.speed = Math.round(cfg.speed * 10f) / 10f;
		}
	}

	private static class SmoothSlider extends SliderWidget {
		private final ThreeSixtyConfig cfg;

		SmoothSlider(int x, int y, int w, int h, ThreeSixtyConfig cfg) {
			super(x, y, w, h, Text.empty(), cfg.smoothness);
			this.cfg = cfg;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Text.translatable("screen.threesixty.smooth", Math.round(cfg.smoothness * 100)));
		}

		@Override
		protected void applyValue() {
			cfg.smoothness = (float) value;
		}
	}
}
