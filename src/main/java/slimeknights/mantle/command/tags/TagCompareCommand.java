package slimeknights.mantle.command.tags;

import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.command.argument.TagSource;
import slimeknights.mantle.command.argument.TagSourceArgument;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Command that lists all values in a tag. */
public class TagCompareCommand {
  /** Tag has no values */
  private static final Component EMPTY = Component.translatable("command.mantle.tag.empty");

  /**
   * Registers this sub command with the root command
   * @param subCommand  Command builder
   */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(source -> MantleCommand.requiresDebugInfoOrOp(source, MantleCommand.PERMISSION_GAME_COMMANDS))
      .then(TagSourceArgument.argument().then(TagSourceArgument.tagArgument("name1").then(TagSourceArgument.tagArgument("name2").executes(TagCompareCommand::run))));
  }

  /**
   * Runs the compare tag command
   * @param context  Tag context
   * @return  Integer return
   * @throws CommandSyntaxException  If invalid values are passed
   */
  private static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    TagSource<?> registry = TagSourceArgument.get(context);
    // get both tag values
    ResourceLocation name1 = context.getArgument("name1", ResourceLocation.class);
    Collection<ResourceLocation> values1 = registry.keysInTag(name1);
    if (values1 == null) {
      throw TagValuesCommand.TAG_NOT_FOUND.create(registry.key().location(), name1);
    }
    ResourceLocation name2 = context.getArgument("name2", ResourceLocation.class);
    Collection<ResourceLocation> values2 = registry.keysInTag(name2);
    if (values2 == null) {
      throw TagValuesCommand.TAG_NOT_FOUND.create(registry.key().location(), name2);
    }

    // replace collections with sets for faster lookup
    // use immutable to preserve order
    values1 = ImmutableList.copyOf(values1);
    values2 = ImmutableList.copyOf(values2);

    // find the differences
    List<ResourceLocation> unique1 = new ArrayList<>();
    List<ResourceLocation> unique2 = new ArrayList<>();
    for (ResourceLocation key : values1) {
      if (!values2.contains(key)) {
        unique1.add(key);
      }
    }
    for (ResourceLocation key : values2) {
      if (!values1.contains(key)) {
        unique2.add(key);
      }
    }

    // building output message
    context.getSource().sendSuccess(() ->
      TagValuesCommand.appendEntries(Component.translatableEscape("command.mantle.compare_tag.success", registry.key().location(), name1, name2), unique1)
        .append("\n\n")
        .append(TagValuesCommand.appendEntries(Component.translatableEscape("command.mantle.compare_tag.success", registry.key().location(), name2, name1), unique2)), true);
    return unique1.size() + unique2.size();
  }
}
