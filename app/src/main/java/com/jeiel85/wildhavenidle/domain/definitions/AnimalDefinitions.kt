package com.jeiel85.wildhavenidle.domain.definitions

import com.jeiel85.wildhavenidle.data.model.AnimalDefinition
import com.jeiel85.wildhavenidle.data.model.HabitatType
import com.jeiel85.wildhavenidle.data.model.Rarity
import com.jeiel85.wildhavenidle.data.model.UnlockCondition

/**
 * 구조해서 돌보는 동물 열일곱. id와 생산 기여는 저장 데이터와 이어지므로 바꾸지 않는다.
 * `description`은 구조 이야기(지어낸 것), `fact`는 실제 생태(출처: docs/ANIMAL_FACTS.md)다.
 */
object AnimalDefinitions {
    private fun of(
        id: String, ko: String, en: String, species: String, rarity: Rarity, bonus: Double, home: HabitatType, meet: UnlockCondition,
        storyKo: String, storyEn: String, factKo: String, factEn: String,
    ) = AnimalDefinition(id, ko, en, species, rarity, bonus, maxRecoveryStage = 20, home, storyKo, storyEn, factKo, factEn, meet)

    val mvpAnimals = listOf(
        of("rabbit_001", "멧토끼", "Korean Hare", "Lepus coreanus", Rarity.COMMON, 0.2, HabitatType.FOREST, UnlockCondition.InitialAnimal,
            "산불이 지나간 숲 가장자리에서 지친 채 발견했어요.", "Found worn out at the edge of a burned forest.",
            "굴을 파지 않고 풀숲의 얕게 팬 자리에서 쉬어요.", "Hares dig no burrow; they rest in shallow hollows in the grass."),
        of("fox_001", "붉은여우", "Red Fox", "Vulpes vulpes", Rarity.COMMON, 0.5, HabitatType.FOREST, UnlockCondition.RecoveryStageReached("rabbit_001", 7),
            "마른 개울에서 물을 찾다가 다리를 다쳤어요.", "Hurt a leg looking for water in a dry stream.",
            "귀가 밝아서 풀숲 속 작은 소리도 알아채요.", "Its hearing picks up small sounds deep in the grass."),
        of("deer_001", "꽃사슴", "Sika Deer", "Cervus nippon", Rarity.UNCOMMON, 1.2, HabitatType.FOREST, UnlockCondition.ReturnedCountReached(1),
            "철조망에 걸려 있던 것을 풀어 데려왔어요.", "Freed from a wire fence and brought in.",
            "여름에는 흰 점이 또렷하고 겨울에는 흐려져요.", "The white spots are clear in summer and fade in winter."),
        of("owl_001", "수리부엉이", "Eurasian Eagle-Owl", "Bubo bubo", Rarity.UNCOMMON, 1.8, HabitatType.FOREST, UnlockCondition.ReturnedCountReached(3),
            "밤길에서 날개를 다쳐 날지 못했어요.", "Hurt a wing at night and could not fly.",
            "깃 가장자리가 부드러워서 거의 소리 없이 날아요.", "Soft feather edges let it fly almost without a sound."),
        of("lynx_001", "스라소니", "Eurasian Lynx", "Lynx lynx", Rarity.RARE, 3.5, HabitatType.MOUNTAIN, UnlockCondition.TracesFound,
            "눈이 녹은 비탈에서 기운 없이 앉아 있었어요.", "Found sitting tired on a slope after the thaw.",
            "귀 끝에 긴 털이 있고 꼬리는 짧고 뭉툭해요.", "It has long ear tufts and a short, blunt tail."),
        of("hedgehog_001", "고슴도치", "Amur Hedgehog", "Erinaceus amurensis", Rarity.COMMON, 2.0, HabitatType.FOREST, UnlockCondition.TracesFound,
            "낙엽이 사라진 길가에서 발견했어요.", "Found by a road where the leaf litter was gone.",
            "겁이 나면 몸을 둥글게 말아 가시를 세워요.", "When afraid it rolls into a ball with its spines up."),
        of("squirrel_001", "청설모", "Red Squirrel", "Sciurus vulgaris", Rarity.COMMON, 6.0, HabitatType.FOREST, UnlockCondition.TracesFound,
            "베인 잣나무 아래에서 발견했어요.", "Found under a felled pine.",
            "겨울이 오면 귀 끝의 털이 길게 자라요.", "Its ear tufts grow long for the winter."),
        of("raccoondog_001", "너구리", "Raccoon Dog", "Nyctereutes procyonoides", Rarity.UNCOMMON, 600.0, HabitatType.FOREST, UnlockCondition.TracesFound,
            "농수로에 빠져 있던 것을 건져 냈어요.", "Pulled out of a farm canal.",
            "갯과 동물 가운데 드물게 겨울잠에 가까운 잠을 자요.", "Rare among dogs and foxes, it sleeps through much of the winter."),
        of("mandarin_001", "원앙", "Mandarin Duck", "Aix galericulata", Rarity.UNCOMMON, 10_000.0, HabitatType.WETLAND, UnlockCondition.TracesFound,
            "버려진 낚싯줄에 다리가 감겨 있었어요.", "Its legs were caught in a lost fishing line.",
            "나무 구멍에 둥지를 틀고, 새끼는 뛰어내려 물로 가요.", "It nests in tree holes, and the ducklings leap down to reach water."),
        of("otter_001", "수달", "Eurasian Otter", "Lutra lutra", Rarity.RARE, 100_000.0, HabitatType.WETLAND, UnlockCondition.TracesFound,
            "하천 보 아래에 갇혀 있었어요.", "Trapped below a river weir.",
            "발가락 사이에 물갈퀴가 있어 헤엄을 잘 쳐요.", "Webbed toes make it a strong swimmer."),
        of("kingfisher_001", "물총새", "Common Kingfisher", "Alcedo atthis", Rarity.UNCOMMON, 400_000.0, HabitatType.WETLAND, UnlockCondition.TracesFound,
            "유리창에 부딪혀 날개를 다쳤어요.", "Hurt a wing flying into a window.",
            "물가 흙벼랑에 굴을 파서 둥지를 틀어요.", "It digs its nest tunnel into an earth bank by the water."),
        of("heron_001", "왜가리", "Grey Heron", "Ardea cinerea", Rarity.UNCOMMON, 2_000_000.0, HabitatType.WETLAND, UnlockCondition.TracesFound,
            "그물에 걸려 깃이 상했어요.", "A net had damaged its feathers.",
            "날 때는 긴 목을 접어요.", "It folds its long neck back in flight."),
        of("waterdeer_001", "고라니", "Water Deer", "Hydropotes inermis", Rarity.UNCOMMON, 8_000_000.0, HabitatType.WETLAND, UnlockCondition.TracesFound,
            "도로 옆 배수로에서 구조했어요.", "Rescued from a ditch beside a road.",
            "수컷은 뿔 대신 긴 송곳니가 있어요.", "Males have long canine teeth instead of antlers."),
        of("crane_001", "재두루미", "White-naped Crane", "Antigone vipio", Rarity.EPIC, 30_000_000.0, HabitatType.WETLAND, UnlockCondition.TracesFound,
            "먼 길을 날다 지쳐 논에 내려앉았어요.", "Came down in a rice field, tired from a long flight.",
            "눈 둘레가 붉고 목덜미가 희어요.", "It has a red face and a white nape."),
        of("marten_001", "담비", "Yellow-throated Marten", "Martes flavigula", Rarity.RARE, 70_000_000.0, HabitatType.MOUNTAIN, UnlockCondition.TracesFound,
            "버려진 철망에서 발을 빼지 못하고 있었어요.", "Its paw was stuck in an old wire mesh.",
            "낮에 다니고, 두세 마리가 함께 다닐 때가 많아요.", "It is active by day, often in twos and threes."),
        of("goral_001", "산양", "Long-tailed Goral", "Naemorhedus caudatus", Rarity.EPIC, 200_000_000.0, HabitatType.MOUNTAIN, UnlockCondition.TracesFound,
            "폭설에 갇혀 기운이 다한 상태였어요.", "Snowed in and out of strength.",
            "벼랑이 많은 높고 가파른 바위산에서 살아요.", "It lives high on steep, rocky mountains full of cliffs."),
        of("bear_001", "반달가슴곰", "Asiatic Black Bear", "Ursus thibetanus", Rarity.LEGENDARY, 500_000_000.0, HabitatType.MOUNTAIN, UnlockCondition.TracesFound,
            "산 아래 마을까지 내려왔다가 구조했어요.", "Rescued after wandering down to a village.",
            "가슴에 초승달 모양의 흰 무늬가 있어요.", "It wears a white crescent on its chest."),
    )
}
