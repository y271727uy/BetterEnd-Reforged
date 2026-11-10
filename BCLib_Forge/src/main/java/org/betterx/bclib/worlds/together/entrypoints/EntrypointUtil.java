package org.betterx.bclib.worlds.together.entrypoints;

import java.util.List;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
@Deprecated
public class EntrypointUtil {
    @ApiStatus.Internal
    public static <T extends WorldsTogetherEntrypoint> List<T> getCommon(Class<T> select) {
        return List.of();
    }

    @ApiStatus.Internal
    public static <T extends WorldsTogetherEntrypoint> List<T> getClient(Class<T> select) {
        return List.of();
    }
}
