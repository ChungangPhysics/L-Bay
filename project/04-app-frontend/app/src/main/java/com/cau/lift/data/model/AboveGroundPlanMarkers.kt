package com.cau.lift.data.model

private fun markers(
    firstNumber: Int,
    sizeFraction: Float,
    vararg centers: Pair<Float, Float>,
): List<PlanMarker> = centers.mapIndexed { index, (x, y) ->
    PlanMarker(firstNumber + index, x, y, sizeFraction)
}

private val upperFloorMarkers = markers(4, .056f,
    .6998f to .4316f, .6373f to .5074f, .6998f to .5074f, .6373f to .5571f,
) + markers(10, .056f, .6373f to .4316f)

internal val aboveGroundPlanMarkers: Map<Int, List<PlanMarker>> = mapOf(
    // 가로 원본(1891 × 831)을 반시계로 돌린 세로 도면의 좌표와 폭을 사용한다.
    1 to (markers(1, .0751f,
        .4260f to .6687f, .3502f to .7359f, .4260f to .7359f, .8827f to .4434f,
        .8135f to .5164f, .8845f to .5164f, .8147f to .5545f,
    ) + markers(8, .0614f, .1907f to .3416f, .2479f to .3416f) +
        markers(10, .0751f, .8117f to .4434f, .3472f to .8104f, .4260f to .8104f)),
    2 to markers(1, .060f,
        .3644f to .6269f, .3539f to .6763f, .4067f to .6763f, .6829f to .4637f,
        .6305f to .5432f, .6829f to .5432f, .6567f to .5923f, .2344f to .3804f,
        .2812f to .3804f, .6305f to .4637f, .3534f to .7562f, .4067f to .7562f,
    ),
    3 to markers(1, .044f,
        .3660f to .5626f, .3509f to .6164f, .3812f to .6164f, .6312f to .4621f,
        .5873f to .5427f, .6312f to .5427f, .6100f to .6017f, .2931f to .3541f,
        .3385f to .3541f, .5873f to .4621f, .3509f to .6982f, .3812f to .6982f,
    ),
    4 to markers(1, .057f,
        .3623f to .5622f, .3508f to .6136f, .3946f to .6136f, .6823f to .4641f,
        .6321f to .5463f, .6823f to .5463f, .6575f to .6126f, .2878f to .3833f,
        .3320f to .3833f, .6321f to .4641f, .3508f to .7023f, .3946f to .7023f,
    ),
    5 to markers(1, .057f,
        .3606f to .5629f, .3496f to .6140f, .3928f to .6140f, .6817f to .4651f,
        .6316f to .5466f, .6826f to .5466f, .6559f to .6050f, .2870f to .3829f,
        .3316f to .3829f, .6306f to .4651f, .3496f to .7056f, .3928f to .7053f,
    ),
    6 to markers(1, .057f,
        .3629f to .5636f, .3487f to .6155f, .3914f to .6155f, .6812f to .4665f,
        .6325f to .5467f, .6822f to .5467f, .6578f to .6120f, .2866f to .3842f,
        .3312f to .3842f, .6311f to .4665f, .3487f to .7047f, .3919f to .7047f,
    ),
    7 to markers(1, .057f,
        .3615f to .5636f, .3500f to .6158f, .3919f to .6158f, .6817f to .4813f,
        .6329f to .5522f, .6817f to .5522f, .6559f to .6079f, .2870f to .3852f,
        .3316f to .3852f, .6329f to .4813f, .3496f to .7068f, .3919f to .7068f,
    ),
    8 to markers(1, .060f,
        .3606f to .5640f, .3496f to .6165f, .3928f to .6165f, .6812f to .4799f,
        .6329f to .5488f, .6812f to .5488f, .6569f to .6068f, .2870f to .3849f,
        .3316f to .3849f, .6329f to .4799f, .3496f to .7068f, .3928f to .7068f,
    ),
    9 to markers(1, .055f,
        .3617f to .5633f, .3497f to .6165f, .3925f to .6165f, .6811f to .4696f,
        .6314f to .5467f, .6815f to .5467f, .6558f to .6086f, .2872f to .3849f,
        .3313f to .3849f, .6314f to .4696f, .3497f to .7068f, .3929f to .7068f,
    ),
    10 to upperFloorMarkers,
    11 to upperFloorMarkers,
    12 to upperFloorMarkers,
)
