import express from 'express';
import { createServer as createViteServer } from 'vite';
import path from 'path';

const app = express();
app.use(express.json());

// ==========================================
// 模拟数据库 (In-Memory Database for Prototype)
// ==========================================

let users = [
  { id: 1, username: 'admin', password: '123', role: 'admin', status: 'active' },
  { id: 2, username: 'user', password: '123', role: 'user', status: 'active' }
];

let inspectionItems: any[] = [];
let itemIdCounter = 1;
const satellites = ['FY-2G', 'FY-2H', 'FY-4A', 'FY-4B'];

const categoryMap: Record<string, string> = {
  '时统时间检查': '时统',
  '时统主机页面各指示状态': '时统',
  '时统监控与 B 码解调时间一致?': '时统',
  '天线状态': '天线',
  '天线方位驱动电机': '天线',
  '天线俯仰驱动电机': '天线',
  '天线方位角度': '天线',
  '天线俯仰角度': '天线',
  '天线塔基温度': '天线',
  '天线塔基湿度': '天线',
  '天线 AGC-A / AGC-B': '天线',
  '天线电平值曲线': '天线',
  '天线 X-AGC / S-AGC / ka-AGC': '天线',
  '测距 / 测距设备监控': '测距',
  '下行信号频谱监视': '信号与信道',
  'RT 分系统设备': '信号与信道',
  '信道监控': '信号与信道',
  '输出功率 / 反射功率': '信号与信道',
  '调制器组在线': '信号与信道',
  '图像 DPS、DPL / 图像输出': '信号与信道',
  '解调器 Eb/n0': '信号与信道',
  '测控在线 / 测控(是否报警)': '测控',
  '遥测待发指令数': '测控',
  'S/DB 文件': '服务器与系统',
  '服务器硬盘状态': '服务器与系统',
  '定轨作业界面': '服务器与系统',
  'OMS 时间表': '服务器与系统',
  '误差示波器': '其他'
};

satellites.forEach(sat => {
  [
    '时统时间检查', '时统主机页面各指示状态', '天线状态', '天线方位驱动电机',
    '天线俯仰驱动电机', '天线方位角度', '天线俯仰角度', '天线塔基温度',
    '天线塔基湿度', '天线 AGC-A / AGC-B', '天线电平值曲线', '下行信号频谱监视',
    'RT 分系统设备', '信道监控', '输出功率 / 反射功率', '调制器组在线',
    '图像 DPS、DPL / 图像输出', '测控在线 / 测控(是否报警)', '测距 / 测距设备监控',
    'S/DB 文件', '服务器硬盘状态', '时统监控与 B 码解调时间一致?', '误差示波器',
    '天线 X-AGC / S-AGC / ka-AGC', '遥测待发指令数', '解调器 Eb/n0', '定轨作业界面', 'OMS 时间表'
  ].forEach(name => {
    inspectionItems.push({ id: itemIdCounter++, satellite: sat, category: categoryMap[name] || '其他', name });
  });
});

// Initial sort to group by category
inspectionItems.sort((a, b) => {
  if (a.satellite !== b.satellite) return a.satellite.localeCompare(b.satellite);
  return a.category.localeCompare(b.category);
});

const dailyRecords: Record<string, any[]> = {};

// 预先生成当天及过去7天的记录，确保后续修改巡检项不会影响这些记录
const initPastRecords = () => {
  const now = new Date();
  for (let i = 0; i <= 7; i++) {
    const d = new Date(now);
    d.setDate(now.getDate() - i);
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    const dateStr = `${year}-${month}-${day}`;

    if (!dailyRecords[dateStr]) {
      dailyRecords[dateStr] = [];
      satellites.forEach(sat => {
        const satItems = inspectionItems.filter(item => item.satellite === sat);
        satItems.forEach(item => {
          dailyRecords[dateStr].push({
            id: `${dateStr}-${sat}-${item.id}`,
            satellite: sat,
            category: item.category || '其他',
            itemId: item.id,
            itemName: item.name,
            status_00: 'pending',
            status_08: 'pending',
            status_16: 'pending',
            inspector_00: null,
            inspector_08: null,
            inspector_16: null,
            remarks: ''
          });
        });
      });
    }
  }
};
initPastRecords();

// ==========================================
// API 路由 (API Routes)
// ==========================================

// 登录
app.post('/api/login', (req, res) => {
  const { username, password } = req.body;
  const user = users.find(u => u.username === username && u.password === password);
  if (user) {
    if (user.status !== 'active') {
      return res.status(403).json({ success: false, message: '账号待管理员审批中，请稍后再试' });
    }
    res.json({ success: true, user: { id: user.id, username: user.username, role: user.role } });
  } else {
    res.status(401).json({ success: false, message: '用户名或密码错误' });
  }
});

// 注册
app.post('/api/register', (req, res) => {
  const { username, password } = req.body;
  if (users.find(u => u.username === username)) {
    return res.status(400).json({ success: false, message: '用户名已存在' });
  }
  // 修复ID生成逻辑，使用自增ID而不是时间戳
  const newId = users.length > 0 ? Math.max(...users.map(u => u.id)) + 1 : 1;
  const newUser = { id: newId, username, password, role: 'user', status: 'pending' };
  users.push(newUser);
  res.json({ success: true, message: '注册成功，请等待管理员审批' });
});

// 获取所有用户 (Admin)
app.get('/api/users', (req, res) => {
  res.json(users);
});

// 添加用户 (Admin)
app.post('/api/users', (req, res) => {
  const { username, password, role, status } = req.body;
  if (users.find(u => u.username === username)) {
    return res.status(400).json({ success: false, message: '用户名已存在' });
  }
  const newId = users.length > 0 ? Math.max(...users.map(u => u.id)) + 1 : 1;
  const newUser = { id: newId, username, password, role: role || 'user', status: status || 'active' };
  users.push(newUser);
  res.json({ success: true, user: newUser });
});

// 更新用户 (Admin)
app.put('/api/users/:id', (req, res) => {
  const id = parseInt(req.params.id);
  const { username, password, role, status } = req.body;
  const index = users.findIndex(u => u.id === id);
  if (index !== -1) {
    if (username && username !== users[index].username && users.find(u => u.username === username)) {
      return res.status(400).json({ success: false, message: '用户名已存在' });
    }
    users[index] = {
      ...users[index],
      username: username || users[index].username,
      password: password || users[index].password,
      role: role || users[index].role,
      status: status || users[index].status
    };
    res.json({ success: true, user: users[index] });
  } else {
    res.status(404).json({ success: false, message: '用户不存在' });
  }
});

// 删除用户 (Admin)
app.delete('/api/users/:id', (req, res) => {
  const id = parseInt(req.params.id);
  users = users.filter(u => u.id !== id);
  res.json({ success: true });
});

// --- 巡检项管理 APIs ---
app.get('/api/inspection-items', (req, res) => {
  res.json(inspectionItems);
});

app.post('/api/inspection-items', (req, res) => {
  const { name, satellite, category } = req.body;
  if (!name) return res.status(400).json({ success: false, message: '巡检项名称不能为空' });
  if (!satellite) return res.status(400).json({ success: false, message: '所属卫星不能为空' });
  const newId = inspectionItems.length > 0 ? Math.max(...inspectionItems.map(i => i.id)) + 1 : 1;
  const newItem = { id: newId, satellite, category: category || '其他', name };
  
  let insertIndex = inspectionItems.length;
  for (let i = inspectionItems.length - 1; i >= 0; i--) {
    if (inspectionItems[i].satellite === newItem.satellite && inspectionItems[i].category === newItem.category) {
      insertIndex = i + 1;
      break;
    }
  }
  if (insertIndex === inspectionItems.length) {
    for (let i = inspectionItems.length - 1; i >= 0; i--) {
      if (inspectionItems[i].satellite === newItem.satellite) {
        insertIndex = i + 1;
        break;
      }
    }
  }
  inspectionItems.splice(insertIndex, 0, newItem);
  
  res.json({ success: true, item: newItem });
});

app.put('/api/inspection-items/category', (req, res) => {
  const { satellite, oldCategory, newCategory } = req.body;
  inspectionItems.forEach(item => {
    if (item.satellite === satellite && item.category === oldCategory) {
      item.category = newCategory;
    }
  });
  res.json({ success: true });
});

app.put('/api/inspection-items/reorder', (req, res) => {
  const { satellite, itemIds } = req.body;
  const otherItems = inspectionItems.filter(i => i.satellite !== satellite);
  const satItems = inspectionItems.filter(i => i.satellite === satellite);
  
  satItems.sort((a, b) => {
    const indexA = itemIds.indexOf(a.id);
    const indexB = itemIds.indexOf(b.id);
    if (indexA === -1) return 1;
    if (indexB === -1) return -1;
    return indexA - indexB;
  });
  
  inspectionItems = [...otherItems, ...satItems];
  res.json({ success: true });
});

app.put('/api/inspection-items/:id', (req, res) => {
  const id = parseInt(req.params.id);
  const { name, satellite, category } = req.body;
  const index = inspectionItems.findIndex(i => i.id === id);
  if (index !== -1) {
    const item = inspectionItems[index];
    item.name = name || item.name;
    
    const oldSatellite = item.satellite;
    const oldCategory = item.category;
    
    item.satellite = satellite || item.satellite;
    if (category !== undefined) item.category = category;
    
    if (oldSatellite !== item.satellite || oldCategory !== item.category) {
      inspectionItems.splice(index, 1);
      
      let insertIndex = inspectionItems.length;
      for (let i = inspectionItems.length - 1; i >= 0; i--) {
        if (inspectionItems[i].satellite === item.satellite && inspectionItems[i].category === item.category) {
          insertIndex = i + 1;
          break;
        }
      }
      if (insertIndex === inspectionItems.length) {
        for (let i = inspectionItems.length - 1; i >= 0; i--) {
          if (inspectionItems[i].satellite === item.satellite) {
            insertIndex = i + 1;
            break;
          }
        }
      }
      inspectionItems.splice(insertIndex, 0, item);
    }
    
    res.json({ success: true, item });
  } else {
    res.status(404).json({ success: false, message: '巡检项不存在' });
  }
});

app.delete('/api/inspection-items/:id', (req, res) => {
  const id = parseInt(req.params.id);
  inspectionItems = inspectionItems.filter(i => i.id !== id);
  res.json({ success: true });
});

// --- 巡检记录 APIs ---
// 获取指定日期的巡检表
app.get('/api/inspections', (req, res) => {
  const date = req.query.date as string;
  if (!date) return res.status(400).json({ message: 'Date is required' });

  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  const todayStr = `${year}-${month}-${day}`;

  const isPastOrToday = date <= todayStr;

  if (!dailyRecords[date]) {
    dailyRecords[date] = [];
    satellites.forEach(sat => {
      const satItems = inspectionItems.filter(item => item.satellite === sat);
      satItems.forEach(item => {
        dailyRecords[date].push({
          id: `${date}-${sat}-${item.id}`,
          satellite: sat,
          category: item.category || '其他',
          itemId: item.id,
          itemName: item.name,
          status_00: 'pending',
          status_08: 'pending',
          status_16: 'pending',
          inspector_00: null,
          inspector_08: null,
          inspector_16: null,
          remarks: ''
        });
      });
    });
  } else if (!isPastOrToday) {
    // Remove items that no longer exist in the template
    dailyRecords[date] = dailyRecords[date].filter(record =>
      inspectionItems.some(i => i.id === record.itemId)
    );

    // 动态合并新添加的巡检项到当天的记录中
    satellites.forEach(sat => {
      const satItems = inspectionItems.filter(item => item.satellite === sat);
      const existingItemIds = dailyRecords[date].filter(r => r.satellite === sat).map(r => r.itemId);
      const missingItems = satItems.filter(item => !existingItemIds.includes(item.id));
      if (missingItems.length > 0) {
        const newRecords = missingItems.map(item => ({
          id: `${date}-${sat}-${item.id}`,
          satellite: sat,
          category: item.category || '其他',
          itemId: item.id,
          itemName: item.name,
          status_00: 'pending',
          status_08: 'pending',
          status_16: 'pending',
          inspector_00: null,
          inspector_08: null,
          inspector_16: null,
          remarks: ''
        }));
        dailyRecords[date].push(...newRecords);
      }
    });

    // Update names and categories to match current template
    dailyRecords[date].forEach(record => {
      const currentItem = inspectionItems.find(i => i.id === record.itemId);
      if (currentItem) {
        record.itemName = currentItem.name;
        record.category = currentItem.category;
      }
    });

    // Ensure daily records are sorted to match the current inspectionItems order
    dailyRecords[date].sort((a, b) => {
      const indexA = inspectionItems.findIndex(i => i.id === a.itemId);
      const indexB = inspectionItems.findIndex(i => i.id === b.itemId);
      return indexA - indexB;
    });
  }
  
  res.json(dailyRecords[date]);
});

// 更新巡检项
app.post('/api/inspections/:id', (req, res) => {
  const { id } = req.params;
  const { date, status_00, status_08, status_16, inspector_00, inspector_08, inspector_16, remarks } = req.body;

  if (!dailyRecords[date]) return res.status(404).json({ message: 'Record not found' });

  const recordIndex = dailyRecords[date].findIndex(r => r.id === id);
  if (recordIndex === -1) return res.status(404).json({ message: 'Record not found' });

  dailyRecords[date][recordIndex] = {
    ...dailyRecords[date][recordIndex],
    status_00: status_00 !== undefined ? status_00 : dailyRecords[date][recordIndex].status_00,
    status_08: status_08 !== undefined ? status_08 : dailyRecords[date][recordIndex].status_08,
    status_16: status_16 !== undefined ? status_16 : dailyRecords[date][recordIndex].status_16,
    inspector_00: inspector_00 !== undefined ? inspector_00 : dailyRecords[date][recordIndex].inspector_00,
    inspector_08: inspector_08 !== undefined ? inspector_08 : dailyRecords[date][recordIndex].inspector_08,
    inspector_16: inspector_16 !== undefined ? inspector_16 : dailyRecords[date][recordIndex].inspector_16,
    remarks: remarks !== undefined ? remarks : dailyRecords[date][recordIndex].remarks,
  };

  res.json(dailyRecords[date][recordIndex]);
});

// ==========================================
// Vite 中间件
// ==========================================
async function startServer() {
  if (process.env.NODE_ENV !== 'production') {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.join(process.cwd(), 'dist');
    app.use(express.static(distPath));
    app.get('*', (req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  const PORT = 3000;
  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Server running on http://localhost:${PORT}`);
  });
}

startServer();
