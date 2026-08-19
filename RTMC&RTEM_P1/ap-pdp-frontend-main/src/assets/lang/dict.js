const dictMap = {
  'EXT': {
    'en': 'EXT',
    'zh': 'EXT'
  },
  'EXTRU03': {
    'en': 'EXTRUDER #3',
    'zh': 'EXT #3'
  },
  'COOLLINE': {
    'en': 'COOLING LINE',
    'zh': '冷却系统'
  },
  'INCLINE CONVEYOR':{
    'en': 'INCLINE CONVEYOR',
    'zh': '上升传送带'
  },
  'DECLINE CONVEYOR': {
    'en': 'DECLINE CONVEYOR',
    'zh': '下降传送带'
  },
  'BLOWOFF CONVEYOR': {
    'en': 'BLOWOFF CONVEYOR',
    'zh': '吹风传送带'
  },
  'LMAC 2/DIVERTER CONVEYOR': {
    'en': 'LMAC 2/DIVERTER CONVEYOR',
    'zh': 'LMAC 2/分流传送带'
  },
  'COOLING CONVEYOR': {
    'en': 'COOLING CONVEYOR',
    'zh': '冷却传送带'
  },
  'PH WATER SYSTEM NALCO': {
    'en': 'PH WATER SYSTEM NALCO',
    'zh': 'PH水系统'
  },
  'ELECCABI': {
    'en': 'ELECTRICAL CABINET',
    'zh': '挤出机电控柜'
  },
  'ELECTRICAL CABINET': {
    'en': 'ELECTRICAL CABINET',
    'zh': '电气控制柜'
  },
  'EXTRUDER': {
    'en': 'EXTRUDER',
    'zh': '挤出机'
  },
  'UPPER MIDDLE EXTRUDR': {
    'en': 'UPPER MIDDLE EXTRUDER',
    'zh': '顶中部挤出机'
  },
  'LOWER MIDDLE EXTRUDR': {
    'en': 'LOWER MIDDLE EXTRUDER',
    'zh': '底中部挤出机'
  },
  'TOP EXTRUDER': {
    'en': 'TOP EXTRUDER',
    'zh': '顶挤出机'
  },
  'BOTTOM EXTRUDER': {
    'en': 'BOTTOM EXTRUDER',
    'zh': '底部挤出机'
  },
  'EXTRUDR HEAD': {
    'en': 'EXTRUDER HEAD',
    'zh': '挤出机头'
  },
  'HYDRAULIC STATION': {
    'en': 'HYDRAULIC STATION',
    'zh': '液压站'
  },
  'FORCED LUBRICATION SYSTEM': {
    'en': 'FORCED LUBRICATION SYSTEM',
    'zh': '集中润滑系统'
  },
  'FEEDDEVI': {
    'en': 'FEEDING DEVICE',
    'zh': '喂料装置'
  },
  'UPPER MIDDLE FEEDING DEVICE': {
    'en': 'UPPER MIDDLE FEEDING DEVICE',
    'zh': '顶中部喂料装置'
  },
  'LOWER MIDDLE FEEDING DEVICE': {
    'en': 'LOWER MIDDLE FEEDING DEVICE',
    'zh': '底中部喂料装置'
  },
  'TOP FEEDING DEVICE': {
    'en': 'TOP FEEDING DEVICE',
    'zh': '顶部喂料装置'
  },
  'BOTTOM FEEDING DEVICE': {
    'en': 'BOTTOM FEEDING DEVICE',
    'zh': '底部喂料装置'
  },
  'TAKEAWAY': {
    'en': 'TAKEAWAY',
    'zh': '接取装置'
  },
  'TAKEAWAY CONVEYOR': {
    'en': 'TAKEAWAY CONVEYOR',
    'zh': '接取传送带'
  },
  'SHRINKAGE CONVEYOR': {
    'en': 'SHRINKAGE CONVEYOR',
    'zh': '收缩传送带'
  },
  'SCALE/LMAC1/MARKING CONVEYOR': {
    'en': 'SCALE/LMAC1/MARKING CONVEYOR',
    'zh': '称重/LMAC1/打字传送带'
  },
  'TCUSYSTE': {
    'en': 'TCU SYSTEM',
    'zh': 'TCU系统'
  },
  'EXTRUDER TCU': {
    'en': 'EXTRUDER TCU',
    'zh': '挤出机TCU'
  },
  'TCU STATION': {
    'en': 'TCU STATION',
    'zh': 'TCU水站'
  },
  'TOP EXTRUDER TCU': {
    'en': 'TOP EXTRUDER TCU',
    'zh': '顶部挤出机TCU'
  },
  'UPPER MIDDLE EXTRUDER TCU': {
    'en': 'BOTTOM EXTRUDER TCU',
    'zh': '顶中部挤出机 TCU'
  },
  'LOWER MIDDLE EXTRUDER TCU': {
    'en': 'LOWER MIDDLE EXTRUDER TCU',
    'zh': '低中部挤出机 TCU'
  },
  'BOTTOM EXTRUDER TCU': {
    'en': 'BOTTOM EXTRUDER TCU',
    'zh': '底部挤出机TCU'
  },
  'EXTRUDER HEAD TCU': {
    'en': 'EXTRUDER HEAD TCU',
    'zh': '挤出机头TCU'
  },
  'WINDUPSY': {
    'en': 'WIND UP SYSTEM',
    'zh': '卷曲系统'
  },
  'WIND UP STATION #1': {
    'en': 'WIND UP STATION #1',
    'zh': '卷曲工位 #1'
  },
  'WIND UP STATION #2': {
    'en': 'WIND UP STATION #2',
    'zh': '卷曲工位 #2'
  },
  'WIND UP STATION #3': {
    'en': 'WIND UP STATION #3',
    'zh': '卷曲工位 #3'
  },
  'WIND UP STATION #4': {
    'en': 'WIND UP STATION #4',
    'zh': '卷曲工位 #4'
  },
  'APPROCH CONVEYOR': {
    'en': 'APPROACH CONVEYOR',
    'zh': '预卷曲传送带'
  },
  'OVERHEAD CONVEYOR': {
    'en': 'OVERHEAD CONVEYOR',
    'zh': '卷曲传送带'
  },
  'MIX': {
    'en': 'MIX',
    'zh': 'MIX'
  },
  'MIXER04': {
    'en': 'MIXER #4',
    'zh': 'MIXER #4'
  },
  'BLACKOIL': {
    'en': 'BLACK OIL SYSTEM',
    'zh': '炭黑及油系统'
  },
  'DAY BIN & SCREW FEEDER': {
    'en': 'DAY BIN & SCREW FEEDER',
    'zh': '日罐和螺杆喂料'
  },
  'WEIGHT HOPPER & CARBON BLACK DISCHARGE': {
    'en': 'WEIGHT HOPPER & CARBON BLACK DISCHARGE',
    'zh': '炭黑称重和炭黑释放'
  },
  'DUST AND FUME CONTAINMENT': {
    'en': 'DUST AND FUME CONTAINMENT',
    'zh': '炭黑除尘'
  },
  'OIL WEIGHT SYSTEM': {
    'en': 'OIL WEIGHT SYSTEM',
    'zh': '油秤系统'
  },
  'CENTRAL VACUUM CLEANING SYSTEM': {
    'en': 'CENTRAL VACUUM CLEANING SYSTEM',
    'zh': '真空炭黑清洁系统'
  },
  'COOLWWAG': {
    'en': 'COOLING AND WIGWAG',
    'zh': '胶片冷却及摆片'
  },
  'FESTOON RACK CONVEYOR': {
    'en': 'FESTOON RACK CONVEYOR',
    'zh': '大链子传送带'
  },
  'FESTOON COOLING SYSTEM': {
    'en': 'FESTOON COOLING SYSTEM',
    'zh': '大链子冷却系统'
  },
  'CHILL AUXILIARIES SYSTEM': {
    'en': 'CHILL AUXILIARIES SYSTEM',
    'zh': '冷却辅助系统'
  },
  'AUTO PICKOUT DEVICE': {
    'en': 'AUTO PICKOUT DEVICE',
    'zh': '自动抓取装置'
  },
  'SAMPLE CONVEYOR': {
    'en': 'SAMPLE CONVEYOR',
    'zh': '取样传送带'
  },
  'WIGWAG CONVEYOR': {
    'en': 'WIGWAG CONVEYOR',
    'zh': '摆片传送带'
  },
  'SKID INDEX CONVEYOR': {
    'en': 'SKID INDEX CONVEYOR',
    'zh': '拍子传送带'
  },
  'DRIVEROM': {
    'en': 'DRIVER AND TRANSFORM',
    'zh': '控制柜及动力控制室'
  },
  'TRANSFORM': {
    'en': 'TRANSFORM',
    'zh': '变压器'
  },
  'MIXER MOTOR DRIVE': {
    'en': 'MIXER MOTOR DRIVE',
    'zh': '密炼机大电机驱动控制柜'
  },
  'IO_BAAF': {
    'en': 'IO_BAAF',
    'zh': 'IO_BAAF 柜'
  },
  'IO_BAUX': {
    'en': 'IO_BAUX',
    'zh': 'IO_BAUX 柜'
  },
  'IO_BCAF': {
    'en': 'IO_BCAF',
    'zh': 'IO_BCAF 柜'
  },
  'IO_BLACK': {
    'en': 'IO_BLACK',
    'zh': 'IO_BLACK 柜'
  },
  'IO_BOSH': {
    'en': 'IO_BOSH',
    'zh': 'IO_BOSH 柜'
  },
  'IO_BTCU': {
    'en': 'IO_BTCU',
    'zh': 'IO_BTCU 柜'
  },
  'IO_CLAUX': {
    'en': 'IO_CLAUX',
    'zh': 'IO_CLAUX 柜'
  },
  'IO_DC': {
    'en': 'IO_DC',
    'zh': 'IO_DC 柜'
  },
  'IO_DRIVE TSR': {
    'en': 'IO_DRIVE TSR',
    'zh': 'IO_DRIVE TSR 柜'
  },
  'IO_LDWN1': {
    'en': 'IO_LDWN1',
    'zh': 'IO_LDWN1 柜'
  },
  'IO_LOP2': {
    'en': 'IO_LOP2',
    'zh': 'IO_LOP2 柜'
  },
  'IO_MIX': {
    'en': 'IO_MIX',
    'zh': 'IO_MIX 柜'
  },
  'IO_MOPLOP': {
    'en': 'IO_MOPLOP',
    'zh': 'IO_MOPLOP 柜'
  },
  'IO_MTCU': {
    'en': 'IO_MTCU',
    'zh': 'IO_MTCU 柜'
  },
  'IO_OIL': {
    'en': 'IO_OIL',
    'zh': 'IO_OIL 柜'
  },
  'IO_PU2': {
    'en': 'IO_PU2',
    'zh': 'IO_PU2 柜'
  },
  'IO_PU': {
    'en': 'IO_PU',
    'zh': 'IO_PU 柜'
  },
  'MIXINGAR': {
    'en': 'MIXING AREA',
    'zh': '密炼主区域'
  },
  'MIXER BODY': {
    'en': 'MIXER BODY',
    'zh': '密炼机机身'
  },
  'GEAR REDUCER': {
    'en': 'GEAR REDUCER',
    'zh': '密炼机减速机'
  },
  'MOTOR': {
    'en': 'MOTOR',
    'zh': '密炼机大电机'
  },
  'MIXER LUBE OIL SYSTEM': {
    'en': 'MIXER LUBE OIL SYSTEM',
    'zh': '密炼机密封圈润滑站'
  },
  'MIXER HYDRAULIC SYSTEM': {
    'en': 'MIXER HYDRAULIC SYSTEM',
    'zh': '密炼机液压系统'
  },
  'MIXER PNEUMATIC CONTROLS': {
    'en': 'MIXER PNEUMATIC CONTROLS',
    'zh': '密炼机气压控制'
  },
  'MIXER TCU': {
    'en': 'MIXER TCU',
    'zh': '密炼机 TCU'
  },
  'PUTUPARE': {
    'en': 'PUT UP AREA',
    'zh': '上料区域'
  },
  'SLAB LOADER CONVEYOR #1': {
    'en': 'SLAB LOADER CONVEYOR #1',
    'zh': '上片机传送带 #1'
  },
  'SLAB SCALE CONVEYOR #1': {
    'en': 'SLAB SCALE CONVEYOR #1',
    'zh': '大料秤 #1'
  },
  'SLAB SCALE CONVEYOR #2': {
    'en': 'SLAB SCALE CONVEYOR #2',
    'zh': '大料秤 #2'
  },
  'BALE LIFT ASSIST DEVICES': {
    'en': 'BALE LIFT ASSIST DEVICES',
    'zh': '真空吊'
  },
  'BALE CUTTER': {
    'en': 'BALE CUTTER',
    'zh': '切胶机'
  },
  'PIGMENT WEIGHT CHECK': {
    'en': 'PIGMENT WEIGHT CHECK',
    'zh': '小料复检秤'
  },
  'ELEVATOR': {
    'en': 'ELEVATOR',
    'zh': '升降梯'
  },
  'TRANSFER CONVEYOR': {
    'en': 'TRANSFER CONVEYOR',
    'zh': '转移传送带'
  },
  'CHARGE CONVEYOR': {
    'en': 'CHARGE CONVEYOR',
    'zh': '投料传送带'
  },
  'SLAB LOADER CONVEYOR #2': {
    'en': 'SLAB LOADER CONVEYOR #2',
    'zh': '上片机传送带 #2'
  },
  'TSRSHEET': {
    'en': 'TSR SHEET',
    'zh': '双螺杆挤出及压片'
  },
  'TSR': {
    'en': 'TSR',
    'zh': 'TSR'
  },
  'TSR TCU': {
    'en': 'TSR TCU',
    'zh': 'TSR TCU'
  },
  'TAKE AWAY CONVEYOR': {
    'en': 'TAKE AWAY CONVEYOR',
    'zh': '接取带'
  },
  'SLURRY CONVEYOR': {
    'en': 'SLURRY CONVEYOR',
    'zh': '隔离剂带'
  },
  'FEED CONVEYOR': {
    'en': 'FEED CONVEYOR',
    'zh': '大链子喂料带'
  },
  'EXHAUST HOODS & VENTILATION EQUIPMENT': {
    'en': 'EXHAUST HOODS & VENTILATION EQUIPMENT',
    'zh': 'RTO 系统'
  },
  'TWIN SCREW DRIVE  MOTOR': {
    'en': 'TWIN SCREW DRIVE MOTOR',
    'zh': '双螺杆驱动电机'
  },
  'ROLL DIE DRIVE MOTOR': {
    'en': 'ROLL DIE DRIVE MOTOR',
    'zh': '压片辊驱动电机'
  }
}

export default dictMap