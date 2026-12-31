package uhc.data.files;

import uhc.arguments.block.BlockPos;

/**
 * The general settings of a UHC, stored in {@code uhc_data.txt}.
 */
public record UhcData(String uhcNumber, String communityName, BlockPos startPosition,
                      int minTraitorRank, int traitorWaitTime) {}
