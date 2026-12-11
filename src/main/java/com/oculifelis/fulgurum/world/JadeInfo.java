package com.oculifelis.fulgurum.world;

import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** A block entity that lists its own Jade lines. The lines are built on the server and sent to the looking player. */
public interface JadeInfo {
    void jadeLines(Consumer<Component> out);
}
