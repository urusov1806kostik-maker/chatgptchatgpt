package com.realcraft.event;

import com.mojang.brigadier.CommandDispatcher;
import com.realcraft.RCConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;

public final class AuditCommand {
    private AuditCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("realcraft").requires(s -> s.hasPermission(2))
                .then(Commands.literal("audit").executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    RecipeAudit.Result r = RecipeAudit.run(src.getLevel());
                    src.sendSuccess(() -> Component.translatable("command.realcraft.audit.summary",
                            r.total(), r.specialised(), r.fallbackOnly(), r.special()).withStyle(ChatFormatting.GOLD), false);
                    if (!RCConfig.GRID_FALLBACK.get() && r.fallbackOnly() > 0) {
                        src.sendFailure(Component.translatable("command.realcraft.audit.fallback_off", r.fallbackOnly()));
                    }
                    if (r.unreachable().isEmpty()) {
                        src.sendSuccess(() -> Component.translatable("command.realcraft.audit.ok").withStyle(ChatFormatting.GREEN), false);
                    } else {
                        src.sendFailure(Component.translatable("command.realcraft.audit.bad", r.unreachable().size()));
                    }
                    try {
                        Path out = src.getServer().getServerDirectory().resolve("realcraft-audit.txt");
                        StringBuilder sb = new StringBuilder("RealCraft recipe audit\n\n");
                        sb.append("Crafting recipes: ").append(r.total()).append('\n');
                        sb.append("Specialised physical recipe: ").append(r.specialised()).append('\n');
                        sb.append("Only via Universal Assembly Workbench: ").append(r.fallbackOnly()).append('\n');
                        sb.append("Special (dynamic) recipes via workbench: ").append(r.special()).append("\n\n");
                        sb.append("Unreachable:\n");
                        r.unreachable().forEach(s -> sb.append("  ").append(s).append('\n'));
                        sb.append("\nFallback-only items:\n");
                        r.fallbackItems().forEach(s -> sb.append("  ").append(s).append('\n'));
                        Files.writeString(out, sb.toString());
                        src.sendSuccess(() -> Component.literal(out.toAbsolutePath().toString()).withStyle(ChatFormatting.GRAY), false);
                    } catch (Exception ex) {
                        src.sendFailure(Component.literal(ex.toString()));
                    }
                    return r.unreachable().isEmpty() ? 1 : 0;
                })));
    }
}
