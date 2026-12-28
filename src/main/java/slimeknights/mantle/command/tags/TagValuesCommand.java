package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.command.argument.TagSource;
import slimeknights.mantle.command.argument.TagSourceArgument;

import java.util.Collection;
import java.util.Objects;

/** Command that lists all values in a tag. */
public class TagValuesCommand {
  /** Tag has no values */
  private static final Component EMPTY = Component.translatable("command.mantle.tag.empty");
  /** Tag type cannot be found */
  protected static final Dynamic2CommandExceptionType TAG_NOT_FOUND = new Dynamic2CommandExceptionType((type, name) -> Component.translatableEscape("command.mantle.tag.not_found", type, name));

  /**
   * Registers this sub command with the root command
   * @param subCommand  Command builder
   */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(source -> MantleCommand.requiresDebugInfoOrOp(source, MantleCommand.PERMISSION_GAME_COMMANDS))
      .then(TagSourceArgument.argument().then(TagSourceArgument.tagArgument("name").executes(TagValuesCommand::run)));
  }

  /** Appends all entries to the given component */
  static MutableComponent appendEntries(MutableComponent base, Collection<ResourceLocation> values) {
    // if no values, print empty
    if (values.isEmpty()) {
      base.append("\n* ").append(EMPTY);
    } else {
      for (ResourceLocation value : values) {
        base.append("\n* " + Objects.requireNonNull(value));
      }
    }
    return base;
  }

  /**
   * Runs the view-tag command
   * @param context  Tag context
   * @return  Integer return
   * @throws CommandSyntaxException  If invalid values are passed
   */
  private static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    TagSource<?> registry = TagSourceArgument.get(context);
    ResourceLocation name = context.getArgument("name", ResourceLocation.class);
    Collection<ResourceLocation> values = registry.keysInTag(name);
    if (values != null) {
      context.getSource().sendSuccess(() -> appendEntries(Component.translatableEscape("command.mantle.view_tag.success", registry.key().location(), name), values), true);
      return values.size();
    }
    throw TAG_NOT_FOUND.create(registry.key().location(), name);
  }
}
