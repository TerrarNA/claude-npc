package dev.shapeshift.client;

import dev.shapeshift.MorphForm;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.EntityType;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Меню выбора формы: вкладки по типам, поиск и постраничный список. */
public class MorphScreen extends Screen {

	private static final int ROWS = 8;
	private static final String[] TAB_NAMES = {"Мобы", "Блоки", "Предметы", "Частицы"};

	// Запоминаем выбор между открытиями меню.
	private static MorphForm.Kind lastKind = MorphForm.Kind.ENTITY;
	private static String lastFilter = "";

	private MorphForm.Kind kind = lastKind;
	private String filter = lastFilter;
	private int page = 0;
	private int totalPages = 1;

	private TextFieldWidget search;
	private ButtonWidget prevButton;
	private ButtonWidget nextButton;
	private final List<ButtonWidget> rows = new ArrayList<>();

	public MorphScreen() {
		super(Text.literal("Выбор формы"));
	}

	@Override
	protected void init() {
		rows.clear();
		int left = width / 2 - 150;

		MorphForm.Kind[] kinds = MorphForm.Kind.values();
		for (int i = 0; i < kinds.length; i++) {
			MorphForm.Kind tabKind = kinds[i];
			addDrawableChild(ButtonWidget.builder(Text.literal(TAB_NAMES[i]), button -> {
				kind = tabKind;
				lastKind = tabKind;
				page = 0;
				refresh();
			}).dimensions(left + i * 76, 20, 74, 20).build());
		}

		search = new TextFieldWidget(textRenderer, left, 46, 300, 18, Text.literal("Поиск"));
		search.setPlaceholder(Text.literal("Поиск..."));
		search.setText(filter);
		search.setChangedListener(text -> {
			filter = text.toLowerCase(Locale.ROOT);
			lastFilter = filter;
			page = 0;
			refresh();
		});
		addDrawableChild(search);
		setInitialFocus(search);

		int bottom = height - 28;
		prevButton = addDrawableChild(ButtonWidget.builder(Text.literal("<"), button -> {
			page--;
			refresh();
		}).dimensions(left, bottom, 40, 20).build());
		nextButton = addDrawableChild(ButtonWidget.builder(Text.literal(">"), button -> {
			page++;
			refresh();
		}).dimensions(left + 260, bottom, 40, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить"), button -> {
			sendCommand("morph reset");
			close();
		}).dimensions(width / 2 - 50, bottom, 100, 20).build());

		refresh();
	}

	private void refresh() {
		for (ButtonWidget row : rows) {
			remove(row);
		}
		rows.clear();

		List<Identifier> ids = idsFor(kind).stream()
			.filter(id -> id.toString().contains(filter))
			.toList();
		totalPages = Math.max(1, (ids.size() + ROWS - 1) / ROWS);
		page = MathHelper.clamp(page, 0, totalPages - 1);

		int left = width / 2 - 150;
		for (int i = 0; i < ROWS; i++) {
			int index = page * ROWS + i;
			if (index >= ids.size()) {
				break;
			}
			Identifier id = ids.get(index);
			ButtonWidget row = ButtonWidget.builder(Text.literal(id.toString()), button -> choose(id))
				.dimensions(left, 72 + i * 22, 300, 20)
				.build();
			addDrawableChild(row);
			rows.add(row);
		}

		prevButton.active = page > 0;
		nextButton.active = page < totalPages - 1;
	}

	private void choose(Identifier id) {
		sendCommand("morph " + kind.asString() + " " + id);
		close();
	}

	private void sendCommand(String command) {
		if (client != null && client.player != null) {
			client.player.networkHandler.sendChatCommand(command);
		}
	}

	private static List<Identifier> idsFor(MorphForm.Kind kind) {
		List<Identifier> result = new ArrayList<>();
		switch (kind) {
			case ENTITY -> {
				for (Identifier id : Registries.ENTITY_TYPE.getIds()) {
					if (Registries.ENTITY_TYPE.get(id) != EntityType.PLAYER) {
						result.add(id);
					}
				}
			}
			case BLOCK -> {
				for (Identifier id : Registries.BLOCK.getIds()) {
					if (!Registries.BLOCK.get(id).getDefaultState().isAir()) {
						result.add(id);
					}
				}
			}
			case ITEM -> {
				for (Identifier id : Registries.ITEM.getIds()) {
					if (Registries.ITEM.get(id) != net.minecraft.item.Items.AIR) {
						result.add(id);
					}
				}
			}
			case PARTICLE -> {
				for (Identifier id : Registries.PARTICLE_TYPE.getIds()) {
					if (Registries.PARTICLE_TYPE.get(id) instanceof SimpleParticleType) {
						result.add(id);
					}
				}
			}
		}
		result.sort(null);
		return result;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 6, 0xFFFFFF);
		context.drawCenteredTextWithShadow(textRenderer,
			Text.literal((page + 1) + " / " + totalPages), width / 2 + 100, height - 22, 0xAAAAAA);
	}
}
