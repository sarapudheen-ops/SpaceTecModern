"use strict";

function ownKeys(object, enumerableOnly) { var keys = Object.keys(object); if (Object.getOwnPropertySymbols) { var symbols = Object.getOwnPropertySymbols(object); enumerableOnly && (symbols = symbols.filter(function (sym) { return Object.getOwnPropertyDescriptor(object, sym).enumerable; })), keys.push.apply(keys, symbols); } return keys; }

function _objectSpread(target) { for (var i = 1; i < arguments.length; i++) { var source = null != arguments[i] ? arguments[i] : {}; i % 2 ? ownKeys(Object(source), !0).forEach(function (key) { _defineProperty(target, key, source[key]); }) : Object.getOwnPropertyDescriptors ? Object.defineProperties(target, Object.getOwnPropertyDescriptors(source)) : ownKeys(Object(source)).forEach(function (key) { Object.defineProperty(target, key, Object.getOwnPropertyDescriptor(source, key)); }); } return target; }

function _defineProperty(obj, key, value) { if (key in obj) { Object.defineProperty(obj, key, { value: value, enumerable: true, configurable: true, writable: true }); } else { obj[key] = value; } return obj; }

function _toConsumableArray(arr) { return _arrayWithoutHoles(arr) || _iterableToArray(arr) || _unsupportedIterableToArray(arr) || _nonIterableSpread(); }

function _nonIterableSpread() { throw new TypeError("Invalid attempt to spread non-iterable instance.\nIn order to be iterable, non-array objects must have a [Symbol.iterator]() method."); }

function _unsupportedIterableToArray(o, minLen) { if (!o) return; if (typeof o === "string") return _arrayLikeToArray(o, minLen); var n = Object.prototype.toString.call(o).slice(8, -1); if (n === "Object" && o.constructor) n = o.constructor.name; if (n === "Map" || n === "Set") return Array.from(o); if (n === "Arguments" || /^(?:Ui|I)nt(?:8|16|32)(?:Clamped)?Array$/.test(n)) return _arrayLikeToArray(o, minLen); }

function _iterableToArray(iter) { if (typeof Symbol !== "undefined" && iter[Symbol.iterator] != null || iter["@@iterator"] != null) return Array.from(iter); }

function _arrayWithoutHoles(arr) { if (Array.isArray(arr)) return _arrayLikeToArray(arr); }

function _arrayLikeToArray(arr, len) { if (len == null || len > arr.length) len = arr.length; for (var i = 0, arr2 = new Array(len); i < len; i++) { arr2[i] = arr[i]; } return arr2; }

var app = new Vue({
  el: '#app',
  data: function data() {
    return {
      dtcSelected: '',
      isPC: false,
      base64ImageMap: {},
      endDivList: [],
      showDivList: [],
      dialogData: {
        show: false,
        title: 'Tip',
        type: 'longText',
        longText: ''
      },
      @template_replace@
      end_item: {},
    }
  },
  mounted: function mounted() {
    // const vConsole = new VConsole()
    this.init();
  },
  created: function created() {
    localStorage.base_title = this.base_title;
    localStorage.base_body = this.base_body;
  },
  methods: {
    /**
     * 展示报错信息
     * @param {*} name
     * @param {*} error
     */
    showError: function showError(name, error) {
      if (this.isPC || this.env !== 'develop') {
        console.error(name + error)
      } else {
        alert(name + error)
      }
    },

    /**
     * 初始化方法
     */
    init: function init() {
      this.initLanguage()
      this.initDomList()
      this.initWindowResize()
      this.isAndroidOrPc()
      this.isListenerScroll() // this.setProgressPc()
    },

    /**
     * 初始化语言
     */
    initLanguage: function initLanguage() {
      if (this.language == 'ir') {
        document.documentElement.classList.add('languageAr')
      }
    },

    /**
     * 初始化DOM列表
     */
    initDomList: function initDomList() {
      this.showDivList = document.getElementsByClassName('showDiv')
      this.endDivList = document.getElementsByClassName('endDiv')
    },

    /**
     * 左侧resize事件
     */
    initWindowResize: function initWindowResize() {
      var _this = this

      window.addEventListener('resize', function () {
        _this.inputFocusEvent()

        _this.listenerScroll()
      })
    },

    /**
     * input聚焦事件
     */
    inputFocusEvent: function inputFocusEvent() {
      if (document.activeElement.tagName === 'INPUT' || document.activeElement.tagName === 'TEXTAREA') {
        document.activeElement.scrollIntoView()
      }
    },

    /**
     * 判断是Android还是Pc
     */
    isAndroidOrPc: function isAndroidOrPc() {
      var _this2 = this

      // if (navigator.appVersion.includes('Windows')) {
      //   this.isPC = true
      // } else {
      //   this.isPC = false
      // }
      if (this.isPC) {
        window.addEventListener('beforeunload', function () {
          // let base_title = localStorage.base_title
          //let base_body = localStorage.base_body
          var addView = localStorage.addView;
          window.localStorage.clear();
          if (addView) localStorage.addView = addView;
          localStorage.base_title = _this2.base_title;
          localStorage.base_body = _this2.base_body;
        });
        window.addEventListener('storage', function (e) {
          if (e.newValue) {
            switch (e.key) {
              case 'clickItem':
                _this2.clickItem(e.newValue)

                break

              case 'setTable':
                _this2.setTableData(e.newValue)

                break

              case 'showEndDiv':
                _this2.showEndDiv(e.newValue)

                break

              case 'toNextNumDiv':
                _this2.toNextNumDiv(e.newValue)

                break
            }
          }
        });

        try {
          window.chrome.webview.addEventListener('message', function (e) {
            if (e.data) {
              switch (e.data.message) {
                case 'setTable':
                  _this2.setTableData(e.data.args);

                  break;

                case 'setMeasured':
                  // alert(e.data.args)
                  //let obj = JSON.parse(e.data.args)
                  _this2.setMeasured(e.data.args);

                  break;

                case 'setProgress':
                  _this2.setProgress(e.data.args);

                  break;

                case 'setDropDownData':
                  _this2.setDropDownData(e.data.args);

                  break;

                case 'setMeasuredAttri':
                  _this2.setMeasuredAttri(e.data.args);

                  break;

                case 'setDropDownBtnDisabled':
                  _this2.setDropDownBtnDisabled(e.data.args);

                  break;
              }
            }
          });
        } catch (e) {
          console.log(e);
        }
      } else {
        var addView = localStorage.addView;
        window.localStorage.clear();
        if (addView) localStorage.addView = addView;
        localStorage.base_title = this.base_title;
        localStorage.base_body = this.base_body;

        if ('addEventListener' in document) {
          // FastClick解决触摸300ms延迟
          document.addEventListener('DOMContentLoaded', function () {
            FastClick.attach(document.body);
          }, false);
        }
      }
    },

    /**
     * 是否需要监听滚动事件
     */
    isListenerScroll: function isListenerScroll() {
      console.log('是否监听btnTips滚动事件: 0不存在；1白底；2黑底', this.hasBtnTips());
      var container = document.getElementById('container');
      container.scrollTo(0, 0);

      if (this.hasBtnTips()) {
        if (container.getAttribute('addScrollHandleFlag') !== '1') {
          container.setAttribute('addScrollHandleFlag', '1');
          container.addEventListener('scroll', this.debounce(this.listenerScroll, 100));
        }

        this.listenerScroll();
      }
    },

    /**
     * 判断是哪种背景按钮tips
     * 0不存在；1白底；2黑底
     */
    hasBtnTips: function hasBtnTips() {
      var showDiv = document.getElementsByClassName('show')[0];
      var btnTips = showDiv.getElementsByClassName('btnTipsBase ')[0];

      if (btnTips) {
        if (btnTips.classList.contains('canTips')) {
          return 2;
        } else {
          return 1;
        }
      } else {
        return 0;
      }
    },

    /**
     * 防抖函数
     */
    debounce: function debounce(func, time) {
      var timeout;
      return function () {
        clearTimeout(timeout);
        timeout = setTimeout(func, time);
      };
    },

    /**
     * 监听滚动事件
     */
    listenerScroll: function listenerScroll() {
      if (!this.hasBtnTips()) {
        return;
      } // alert(333)


      var num = 13;
      var container = document.getElementById('container');
      var showDiv = document.getElementsByClassName('show')[0];
      var btnTips = showDiv.getElementsByClassName('btnTipsBase ')[0];
      var scrollHeight = showDiv.getBoundingClientRect().height;
      var btnTipsHeight = btnTips ? btnTips.getBoundingClientRect().height : 0;
      var showBtnTips = scrollHeight - container.scrollTop - container.clientHeight - num > btnTipsHeight;
      var btnTipsRelative = scrollHeight + btnTipsHeight > container.clientHeight - num;

      if (btnTips.classList.contains('relative')) {
        btnTipsRelative = scrollHeight > container.clientHeight - num;
      } // console.log(scrollHeight, container.scrollTop, container.clientHeight, btnTipsHeight)


      if (showDiv.classList.contains('endDiv')) {
        var endUlHeight = showDiv.getElementsByClassName('endUl')[0].getBoundingClientRect().height;
        var endTipsRelative = endUlHeight + btnTipsHeight > container.clientHeight - num;

        if (endTipsRelative) {
          btnTips.classList.add('relative');
        } else {
          btnTips.classList.remove('relative');
        }
      } else {
        if (btnTipsRelative) {
          btnTips.classList.add('relative');
        } else {
          btnTips.classList.remove('relative');
        }
      }

      if (this.hasBtnTips() === 2) {
        if (showBtnTips) {
          btnTips.classList.add('btnTipsBox');
          btnTips.classList.remove('btnExplainBox');
        } else {
          btnTips.classList.add('btnExplainBox');
          btnTips.classList.remove('btnTipsBox');
        }
      }
    },

    /**
     * 重置监听滚动事件
     */
    reloadListenerScroll: function reloadListenerScroll() {
      var _this3 = this;

      setTimeout(function () {
        _this3.listenerScroll();
      }, 0);
    },

    /**
     * 设置dtc故障码状态
     * @param {*} id
     * @param {*} condition
     * @param {*} boolean
     */
    setDtcStatus: function setDtcStatus(id, condition, boolean) {
      try {
        var _arr = [];

        if (id.includes('[')) {
          var idArr = JSON.parse(id);
          _arr = this.updateDivData[idArr[0]][idArr[1]].data.list;
        } else {
          _arr = this[id].list;
        }

        var index = _arr.findIndex(function (o) {
          return o.condition === condition;
        });

        _arr[index].finish = boolean;
      } catch (error) {
        this.showError('leftDetail__setDtcStatus__', error);
      }
    },

    /**
     * 监听dtc故障码选中
     * @param {Object} item
     * @param {Array} list
     */
    changeDtc: function changeDtc(item, list, multiple) {
      try {
        console.log('changeDtc', item, list, multiple);

        if (multiple) {
          if (item.checked) {
            item.checked = false;
            this.dtcDelView(item);
          } else {
            item.checked = true;
            this.dtcAddView(item, multiple);
          }
        } else {
          if (item.checked) {
            return;
          }

          list.forEach(function (e) {
            return e.checked = false;
          });
          item.checked = true;
          this.dtcAddView(item);
        }
      } catch (error) {
        this.showError('leftDetail__changeDtc__', error);
      }
    },

    /**
     * dtc添加流程视图
     * @param {Object} item
     */
    dtcDelView: function dtcDelView(item) {
      var selectList = localStorage.addView ? JSON.parse(localStorage.addView) : [];
      var index = null;
      selectList.forEach(function (i, g) {
        if (i.condition == item.condition) {
          index = g;
        }
      });
      selectList.splice(index, 1);
      var json = JSON.stringify(selectList);
      localStorage.addView = '';
      localStorage.addView = json;

      if (this.isPC) {
        try {
          var json3 = {
            message: 30,
            args: selectList
          };
          window.chrome.webview.postMessage(json3);
        } catch (e) {}
      } else {
        window.AutelJniCall.SetParam('changeDtc', json);
      }
    },
    dtcAddView: function dtcAddView(item, multiple) {
      console.log('dtcAddView', multiple);

      if (multiple) {
        console.log('localStorage', localStorage);
        console.log('localStorage.addView', localStorage.addView);
        localStorage.addView = localStorage.addView ? localStorage.addView : '';
        console.log('localStorage.addView', localStorage.addView);
        var selectList = [];
        console.log('111');
        if (localStorage.addView) selectList = JSON.parse(localStorage.addView);
        selectList.push(item);
        console.log(selectList);
        var json = JSON.stringify(selectList);
        localStorage.addView = '';
        localStorage.addView = json;

        if (this.isPC) {
          try {
            var json3 = {
              message: 30,
              args: selectList
            };
            window.chrome.webview.postMessage(json3);
          } catch (e) {
            localStorage.addView = '';
            localStorage.addView = json;
            this.deleteView(item.gotoStepNo);
            this.addView(JSON.stringify(item.viewList));
          }
        } else {
          console.log(json);
          window.AutelJniCall.SetParam('changeDtc', json);
        }
      } else {
        var _json = JSON.stringify(item);

        if (this.isPC) {
          try {
            var _json2 = {
              message: 30,
              args: item
            };
            window.chrome.webview.postMessage(_json2);
          } catch (e) {
            localStorage.addView = '';
            localStorage.addView = _json;
            this.deleteView(item.gotoStepNo);
            this.addView(JSON.stringify(item.viewList));
          }
        } else {
          window.AutelJniCall.SetParam('changeDtc', _json);
        }
      }
    },

    /**
     * 获取DTC选择信息
     */
    getChangeDtc: function getChangeDtc() {
      var showDiv = document.getElementsByClassName('show')[0];
      var checkboxList = showDiv.getElementsByClassName('checkbox');
      var changeDtcItem = '';

      _toConsumableArray(checkboxList).forEach(function (item) {
        if (item.classList.contains('checked')) {
          changeDtcItem = item.getAttribute('changeDtcItem');
        }
      });

      window.AutelJniCall.SetParam('changeDtc', changeDtcItem);
    },

    /**
     * 删除视图
     * @param {*} index
     */
    deleteView: function deleteView(index) {
      this.updateDivData.splice(index);
    },

    /**
     * 更新视图
     * @param {*} json
     * @param {*} index
     */
    updateView: function updateView(json, index) {
      var _this4 = this,
          _this$updateDivData;

      //console.log(5555)
      this.deleteView(index);
      this.$nextTick(function () {
        _this4.addView(json);
      }); //alert(111+json)
      //const arr = JSON.parse(json)
      // const leng = this.updateDivData.length
      // console.log(leng,index)

      (_this$updateDivData = this.updateDivData).splice.apply(_this$updateDivData, [index, leng - index].concat(_toConsumableArray(arr)));

      console.log(this.updateDivData.length);
    },

    /**
     * 添加updateDivBox视图
     * @param {JSON} json
     */
    addView: function addView(json) {
      try {
        var _this$updateDivData2;

        console.log(json);
        var obj = JSON.parse(json);

        (_this$updateDivData2 = this.updateDivData).push.apply(_this$updateDivData2, _toConsumableArray(obj)); //console.log(this.updateDivData)

      } catch (error) {
        this.showError('leftDetail__addView__', error);
      }
    },

    /**
     * //子ABL返回
     * @param {*} json
     */
    toNextNumDiv: function toNextNumDiv(json) {
      var _JSON$parse = JSON.parse(json),
          type = _JSON$parse.type,
          from = _JSON$parse.from;

      if (type === 2) {
        this.deleteView(from - 2);
      }
    },

    /**
     * 修改动态showDiv组件里面的单个步骤页面
     * @param {*} step
     * @param {*} json
     */
    setContent: function setContent(step, json) {
      var _this5 = this;

      try {
        console.log(json);
        this.removeUrlColor(step);
        var obj = JSON.parse(json);
        this.updateDivData.splice(step, 1, obj);
        this.$nextTick(function () {
          _this5.clearAllTableEchart();
        });
      } catch (error) {
        this.showError('leftDetail__setContent__', error);
      }
    },

    /**
     * 清空点击后的urlColor
     * @param {*} step
     */
    removeUrlColor: function removeUrlColor(step) {
      var updateDivDom = document.getElementsByClassName('updateDivBox')[0];
      var showDivList = updateDivDom.getElementsByClassName('showDiv');
      var list = showDivList[step].getElementsByClassName('urlColorSpan');

      _toConsumableArray(list).forEach(function (item) {
        item.classList.remove('actived');
      });
    },

    /**
     * 展示详情
     * @param {展示详情json} objStr
     */
    clickItem: function clickItem(objStr) {
      var _this6 = this;

      try {
        //alert(this.updateDivData.length)
        //alert(objStr)
        this.closeDialog();
        var obj = JSON.parse(objStr);
        var targetIndex = obj.index;
        this.titleBoxData.title = obj.title;

        for (var j = 0; j < this.showDivList.length; j++) {
          this.showDivList[j].classList.remove('show');
          this.showDivList[j].classList.add('hidden');
        }

        this.showDivList[targetIndex].classList.add('show');
        this.showDivList[targetIndex].classList.remove('hidden');
        this.$nextTick(function () {
          _this6.isListenerScroll();
        });
      } catch (error) {
        this.showError('leftDetail__clickItem__', error);
      }
    },

    /**
     * 展示endDiv
     * @param {JSON} json
     * @param {Boolean} boolean
     */
    showEndDiv: function showEndDiv(json, boolean) {
      var _this7 = this;

      try {
        var param = JSON.parse(json);
        this.titleBoxData.title = this.globalization.titleBoxDataTitle;

        for (var j = 0; j < this.showDivList.length; j++) {
          this.showDivList[j].classList.remove('show');
          this.showDivList[j].classList.add('hidden');
        }

        this.endDivList[0].classList.add('show');
        this.endDivList[0].classList.remove('hidden');

        if (param.problem) {
          this.end_item = param;
        } else {
          this.end_item = _objectSpread(_objectSpread({}, param), this.end_item_default);
        }

        this.end_item.problem.hidden = boolean;
        this.$nextTick(function () {
          _this7.isListenerScroll();
        });
      } catch (error) {
        this.showError('leftDetail__showEndDiv__', error);
      }
    },

    /**
     * 点击icon设置右边导航栏tabs页面
     * @param {String} json
     */
    setRightTabs: function setRightTabs(json) {
      if (this.isPC) {
        localStorage.rightTabs = '';
        localStorage.rightTabs = json;
      } else {
        var obj = {
          position: 'left',
          data: JSON.parse(json)
        };
        jsonData = JSON.stringify(obj);
        window.AutelJniCall.SetParam('clickIcon', jsonData);
      }
    },

    /**
     * 设置Base64ImageMap
     * @param {*} json
     */
    setBase64ImageMap: function setBase64ImageMap(json) {
      var obj = JSON.parse(json);
      var list = Object.keys(this.base64ImageMap);
      var src = Object.keys(obj)[0];

      if (!list.includes(src)) {
        this.base64ImageMap = _objectSpread(_objectSpread({}, this.base64ImageMap), obj);
      }
    },

    /**
     * 显示大图
     * @param {*} src
     */
    showBigImg: function showBigImg(src) {
      var base64 = this.base64ImageMap[src];

      if (this.isPC) {
        console.log('showBigImg_pc', base64.slice(0, 100));
      } else {
        window.AutelJniCall.SetParam('showBigImg', base64);
      }
    },

    /**
     * 点击icon跳转购买app
     * @param {String} file
     */
    goShoppingApp: function goShoppingApp(file) {
      if (this.isPC) {
        alert('goShoppingApp__' + file);
      } else {
        window.AutelJniCall.SetParam('goShoppingApp', file);
      }
    },

    /**
     * 远程诊断
     * @param {String} file
     */
    goRemoteDiagnosis: function goRemoteDiagnosis(file) {
      if (this.isPC) {
        alert('远程诊断__' + file);
      } else {
        window.AutelJniCall.SetParam('goRemoteDiagnosis', file);
      }
    },

    /**
     * 外部网站
     * @param {*} file
     */
    goHttpUrl: function goHttpUrl(file) {
      if (this.isPC) {
        alert('外部网站__' + file);
      } else {
        window.AutelJniCall.SetParam('goHttpUrl', file);
      }
    },

    /**
     * 增加流程树
     * @param {*} file
     */
    addStatusTree: function addStatusTree(file) {
      console.log('增加流程树__' + file);

      try {
        if (this.isPC) {
          localStorage.referSub = '';
          localStorage.referSub = file;
          var obj = JSON.parse(file);
          this.addView(JSON.stringify(obj.viewList));
        } else {
          window.AutelJniCall.SetParam('referSub', file);
        }
      } catch (error) {
        this.showError('leftDetail__addStatusTree__', error);
      }
    },

    /**
     * 打开弹窗
     */
    openDialog: function openDialog(type, json) {
      this.dialogData.show = true;

      if (type === 'longText') {
        this.dialogData.longText = json;
      }
    },

    /**
     * 关闭弹窗
     */
    closeDialog: function closeDialog() {
      this.dialogData.show = false;
    },

    /**
     * 获取测量值
     */
    getMeasured: function getMeasured(id) {
      if (this.isPC) {
        try {
          var json3 = {
            message: 31,
            args: id
          };
          window.chrome.webview.postMessage(json3);
        } catch (error) {
          document.getElementById(id).value = Math.floor(Math.random() * 10000);
        }
      } else {
        window.AutelJniCall.SetParam('getMeasured', id);
      } // 当 value 改变时 强制触发 textarea 的 input 事件


      var evt = document.createEvent('UIEvents');
      evt.initUIEvent('input', true, true);
      setTimeout(function () {
        document.querySelector("#".concat(id)).dispatchEvent(evt);
      }, 0);
    },

    /**
     * 设置input测量值
     * @param {*} id
     * @param {*} value
     */
    setMeasured: function setMeasured(json) {
      var obj = JSON.parse(json); // 标记这个 meatureInput 组件是通过调用 setMeasured 这个方法改变内容的

      localStorage[obj.id] = JSON.stringify({
        id: obj.id,
        flag: true // 调用了 setMeasured 

      });
      document.getElementById(obj.id).value = obj.val; // 将改变的 value 赋值给 input 组件所传入的对象
      // this.$set(this[obj.id], 'value', obj.val)
      // 当 value 改变时 强制触发 textarea 的 input 事件

      var evt = document.createEvent('UIEvents');
      evt.initUIEvent('input', true, true);
      setTimeout(function () {
        document.getElementById(obj.id).dispatchEvent(evt);
      }, 0);
      var obj2 = {
        id: obj.id,
        value: obj.val
      };

      if (this.isPC) {
        console.log(obj);

        try {
          var json3 = {
            message: 32,
            args: {
              id: obj.id,
              val: obj.val
            }
          }; //alert(JSON.stringify(json3))

          window.chrome.webview.postMessage(json3);
        } catch (e) {
          console.log(e);
        }
      } else {
        window.AutelJniCall.SetParam('notifyMeasuredVal', JSON.stringify(obj2));
      }
    },

    /**
    * 展开下拉框
    */
    openSelect: function openSelect() {
      console.log('展开下拉框');
    },

    /**
    * 设置input测量值按钮禁用状态
    * {id: id, btnStatus: 'disenabled',unit: ''}
    * @param {*} json
    */
    setMeasuredAttri: function setMeasuredAttri(json) {
      try {
        var obj = JSON.parse(json);

        if (obj.isUpdateArr) {
          var _arr2 = JSON.parse(obj.id);

          Object.assign(this.updateDivData[+_arr2[0]][+_arr2[1]].data, obj);
        } else {
          var id = obj.id;
          Object.assign(this[id], obj);
        }
      } catch (error) {
        this.showError('leftDetail__SetMeasuredAttr__', error);
      }
    },
     setElement: function setElement(json) {
      try {
		  //alert(json)
        var obj = JSON.parse(json)
        if (obj.isUpdateArr) {
          var _arr2 = JSON.parse(obj.id)
          Object.assign(this.updateDivData[+_arr2[0]][+_arr2[1]].data, obj)
        } else {
          var id = obj.id
          Object.assign(this[id], obj)
        }
      } catch (error) {
        this.showError('leftDetail__SetMeasuredAttr__', error)
      }
    },
    /**
     * 获取下拉框值
     */
    getSelectVal: function getSelectVal(id) {
      if (this.isPC) {
        try {
          var json3 = {
            message: 34,
            args: id
          };
          window.chrome.webview.postMessage(json3);
        } catch (error) {// document.getElementById(id).value = Math.floor(Math.random() * 10000)
        }
      } else {
        window.AutelJniCall.SetParam('getSelectVal', id);
      }
    },

    /**
     * 设置下拉框值
     * @param {*} json
     */
    setDropDownData: function setDropDownData(json) {
      try {
        var obj = JSON.parse(json);
        var hasIndex = obj.hasOwnProperty('selIndex');
        var hasValue = obj.hasOwnProperty('selValue');
        var isUpdateArr = obj.isUpdateArr;
        var updateObj = {};

        if (isUpdateArr) {
          var _arr3 = JSON.parse(obj.id);

          updateObj = this.updateDivData[+_arr3[0]][+_arr3[1]].data;
        } else {
          updateObj = this[obj.id];
        }

        if (hasIndex && !hasValue) {
          // 只有index
          //obj.selValue = "";
          updateObj.list.map(function (item) {
            if (item.index === obj.selIndex) {
              obj.selValue = item.value;
            }
          });
        } else if (!hasIndex && hasValue) {
          // 只有value
          updateObj.list.map(function (item) {
            if (item.value === obj.selValue) {
              obj.selIndex = item.index;
            }
          });
        }

        Object.assign(updateObj, obj); //console.log(obj)
        //console.log(updateObj)

        console.log(this[obj.id]);
        this.notifySelectVal(obj);
      } catch (error) {
        this.showError('leftDetail__setDropDownData__', error);
      }
    },

    /**
     * 设置下拉框按钮禁用状态
     * {id: id, btnStatus: 'disenabled'}
     * @param {*} json
     */
    setDropDownBtnDisabled: function setDropDownBtnDisabled(json) {
      try {
        var obj = JSON.parse(json);

        if (obj.isUpdateArr) {
          var _arr4 = JSON.parse(obj.id);

          Object.assign(this.updateDivData[+_arr4[0]][+_arr4[1]].data, obj);
        } else {
          var id = obj.id;
          Object.assign(this[id], obj);
        }
      } catch (error) {
        this.showError('leftDetail__setDropDownBtnDisabled__', error);
      }
    },

    /**
     * 通知下拉框选中值
     * @param {*} obj
     */
    notifySelectVal: function notifySelectVal(obj) {
      if (this.isPC) {
        console.log('通知下拉框', obj); // console.log(obj)

        try {
          var json3 = {
            message: 33,
            args: {
              id: obj.id,
              selIndex: obj.selIndex,
              selValue: obj.selValue
            }
          }; //alert(JSON.stringify(json3))

          window.chrome.webview.postMessage(json3);
        } catch (e) {
          console.log(e);
        }
      } else {
        window.AutelJniCall.SetParam('notifySelectVal', JSON.stringify(obj));
      }
    },

    /**
       * 设置表格数据
       * @param {表格JSON} json
       */
    setTableData: function setTableData(json) {
      var _this8 = this;

      try {
        //alert(json)
        var obj = JSON.parse(json);

        if (obj.isUpdateArr) {
          var _arr5 = JSON.parse(obj.id);

          this.updateDivData[+_arr5[0]][+_arr5[1]].data = obj;
        } else {
          //alert(666+json)
          var id = obj.id;
          this[id] = obj; // alert(888+JSON.stringify(this[id]))
        }

        if (obj.hasEchart) {
          this.initEchartTime(obj.id);
          this.setEcharts(obj);
        }

        this.$nextTick(function () {
          _this8.listenerScroll();
        });
      } catch (error) {
        // alert(error)
        this.showError('leftDetail__setTableData__', error);
      }
    },

    /**
     * 展开Echart
     */
    openEchart: function openEchart() {
      var _this9 = this;

      this.$nextTick(function () {
        _this9.listenerScroll();
      });
    },

    /**
     * 初始化Echart时间
     * @param {*} id 
     */
    initEchartTime: function initEchartTime(id) {
      var tableDom = document.getElementById(id);
      var flag = tableDom.getAttribute('initTime');

      if (!flag) {
        tableDom.setAttribute('initTime', new Date().getTime());
      }
    },

    /**
     * 设置表格echart数组索引
     * @param {*} index 
     */
    setEchartTextIndex: function setEchartTextIndex(index) {
      //alert(this.echartTextIndex)
      this.echartTextIndex = index;
    },

    /**
     * PC设置Echart
     */
    setEchartPc: function setEchartPc(flag) {
      var _this10 = this;

      var obj = this.begin_item3; // let obj = this.updateDivData[1][0].data
      // obj.id = JSON.stringify([1, 0])

      var i = 0;
      this.echartTextIndex = 0;
      clearInterval(window['timer666']);
      window['timer666'] = setInterval(function () {
        i++;
        obj.trList[1][obj.echartValueIndex].text = [1, Math.random() * 100, Math.random() * 1];
        obj.trList[3][obj.echartValueIndex].text = [parseInt(Math.random() * -60), Math.random() * 1, Math.random() * 1]; // obj.trList[3][obj.echartValueIndex].text = [Math.random() * -1 + Math.random() * 1, 1, i + 39]
        // if (i < 4) {
        //   obj.trList[3][obj.echartValueIndex].text = [0, 0, '']
        // }
        // if (i > 21) {
        //   obj.trList[3][obj.echartValueIndex].text = [0, 0, i + 570]
        // }
        // if (i > 51) {
        //   obj.trList[1][obj.echartValueIndex].text = [Math.random() * -20, Math.random() * 20, Math.random() * 20]
        //   obj.trList[3][obj.echartValueIndex].text = [
        //     parseInt(Math.random() * -600),
        //     parseInt(Math.random() * 600),
        //     i - 60,
        //   ]
        // }

        _this10.setTableData(JSON.stringify(obj));
      }, 200);

      if (flag) {
        setTimeout(function () {
          clearInterval(window['timer666']);
        }, 200);
      } else {
        setTimeout(function () {
          clearInterval(window['timer666']); // this.echartTextIndex = 2
          // setTimeout(() => {
          //   clearInterval(window['timer666'])
          // }, 800)
          // this.clearTableEchart(JSON.stringify(obj))
          // this.clearAllTableEchart()
        }, 15000);
      }
    },

    /**
     * 设置Echarts
     * * @param {*} obj
     */
    setEcharts: function setEcharts(obj) {
      var _this11 = this;

      var arr = obj.trList;
      arr.map(function (item, index) {
        // if (index % 2 === 1) {
          _this11.setEchart(obj, index + 1);
        // }
      });
    },

    /**
     * 设置Echart
     * @param {*} obj
     * @param {*} trIndex
     */
    setEchart: function setEchart(obj, trIndex) {
      try {
        var addData = function addData() {
          var now = new Date().getTime();
          dateList.push(formatSecond(now - initTime));

          if (Array.isArray(obj.trList[trIndex - 1][obj.echartValueIndex].text)) {
            window['echartValList_' + obj.id + trIndex + 0].push(obj.trList[trIndex - 1][obj.echartValueIndex].text[0]);
            window['echartValList_' + obj.id + trIndex + 1].push(obj.trList[trIndex - 1][obj.echartValueIndex].text[1]);
            window['echartValList_' + obj.id + trIndex + 2].push(obj.trList[trIndex - 1][obj.echartValueIndex].text[2]);
          } else {
            valList.push(obj.trList[trIndex - 1][obj.echartValueIndex].text);
          } // 使用Set区分时间


          var dateListSet = dateList.map(function (o) {
            return o.slice(0, -3);
          });

          var xList = _toConsumableArray(new Set(dateListSet));

          if (xList.length > 10) {
            // 超出10个删去最早的1个
            xList.shift();
            var firstIndex = dateList.findIndex(function (o) {
              return o.slice(0, -3) === xList[0];
            });
            dateList.splice(0, firstIndex);

            if (Array.isArray(obj.trList[trIndex - 1][obj.echartValueIndex].text)) {
              window['echartValList_' + obj.id + trIndex + 0].splice(0, firstIndex);
              window['echartValList_' + obj.id + trIndex + 1].splice(0, firstIndex);
              window['echartValList_' + obj.id + trIndex + 2].splice(0, firstIndex);
            } else {
              valList.splice(0, firstIndex);
            }
          }
        };

        var formatSecond = function formatSecond(value) {
          var millisecond = value % 1000; // 毫秒

          var second = parseInt(value / 1000); // 秒

          var minute = 0; // 分

          var result = '';

          if (second >= 60) {
            minute = parseInt(second / 60);
            second = parseInt(second % 60);
          }

          if (millisecond >= 0 && millisecond < 10) {
            millisecond = '00';
          } else if (millisecond >= 10 && millisecond < 100) {
            millisecond = '0' + millisecond.toString().slice(0, 1);
          } else {
            millisecond = millisecond.toString().slice(0, 2);
          }

          if (second >= 0 && second < 10) {
            second = '0' + second;
          }

          if (minute >= 0 && minute < 10) {
            result = '0' + parseInt(minute) + ':' + second + ':' + millisecond;
          } else {
            result = parseInt(minute) + ':' + second + ':' + millisecond;
          }

          return result;
        };

        var myChartDom = document.getElementById("echart".concat(obj.id).concat(trIndex));
        var tableDom = document.getElementById(obj.id);
        var initTime = +tableDom.getAttribute('initTime') || new Date().getTime();

        if (!myChartDom) {
          return;
        }

        tcharts.init(myChartDom);
        var dateList = [],
            valList = [];

        if (window['echartDateList_' + obj.id + trIndex]) {
          dateList = window['echartDateList_' + obj.id + trIndex];
        } else {
          window['echartDateList_' + obj.id + trIndex] = dateList;
        }

        if (window['echartValList_' + obj.id + trIndex + this.echartTextIndex]) {
          valList = window['echartValList_' + obj.id + trIndex + this.echartTextIndex];
        } else {
          window['echartValList_' + obj.id + trIndex + 0] = [];
          window['echartValList_' + obj.id + trIndex + 1] = [];
          window['echartValList_' + obj.id + trIndex + 2] = [];
          window['echartValList_' + obj.id + trIndex + this.echartTextIndex] = valList;
        }

        addData();
        tcharts.setOption(myChartDom, valList, dateList);
      } catch (error) {
        //alert(6+error)
        this.showError('leftDetail__setEchart__', error);
      }
    },

    /**
     * 清空全部表格Echart
     */
    clearAllTableEchart: function clearAllTableEchart() {
      var tableList = document.getElementsByClassName('tableBox');
      var echartTableList = [];

      _toConsumableArray(tableList).map(function (item) {
        if (item.getAttribute('initTime')) {
          echartTableList.push(item);
        }
      });

      echartTableList.map(function (item, index) {
        item.setAttribute('initTime', '');
      });
      Object.keys(window).map(function (item, index) {
        if (item.includes('echartTable')) {
          window[item].forEach(function (tr, index) {
            if (index % 2 === 1) {
              tr.forEach(function (td) {
                if (td.echartIcon === 'off') {
                  td.echartIcon = 'open';
                }
              });
            } else {
              tr.forEach(function (td) {
                if (td.hasOwnProperty('echart')) {
                  td.echart.show = false;
                }
              });
            }
          });
        }

        if (item.includes('echartDateList_') || item.includes('echartValList_')) {
          // 清空图表X轴Y轴数据
          window[item] = [];
        }
      });
    },

    /**
     * 清空单个表格Echart
     */
    clearTableEchart: function clearTableEchart(json) {
      try {
        var obj = JSON.parse(json);
        var _arr6 = window['echartTable' + obj.id];
        var iconIndex = obj.echartIconIndex;
        var tableDom = document.getElementById(obj.id);
        tableDom.setAttribute('initTime', '');

        _arr6.forEach(function (item, index) {
          if (index % 2 === 1) {
            item[iconIndex].echartIcon = 'open';
          } else {
            if (item[iconIndex].hasOwnProperty('echart')) {
              item[iconIndex].echart.show = false;
            }
          }
        });

        Object.keys(window).map(function (item, index) {
          if (item.includes('echartDateList_' + obj.id) || item.includes('echartValList_' + obj.id)) {
            // 清空图表X轴Y轴数据
            window[item] = [];
          }
        });
      } catch (error) {
        this.showError('clearTableEchart__', error);
      }
    },

    /**
     * 设置进度条
     * @param {*} json 
     */
    setProgress: function setProgress(json) {
      try {
        var obj = JSON.parse(json);
        this[obj.id] = obj.data;
      } catch (error) {
        this.showError(error);
      }
    },

    /**
     * PC模拟设置进度条
     */
    setProgressPc: function setProgressPc() {
      var _this12 = this;

      var obj = {
        id: 'progress1',
        data: {
          id: 'progress1',
          num: 0,
          total: '30s'
        }
      };
      setInterval(function () {
        if (obj.data.num < 30) {
          obj.data.num++;
        } else {
          obj.data.num = 0;
        }

        var json = JSON.stringify(obj);

        _this12.setProgress(json);
      }, 300);
    }
  },

  /**
     * 输入框值的转换
     */
  dealInputValue: function dealInputValue(oldVal, regType) {
    var newVal = '';

    switch (regType) {
      case 0:
        newVal = oldVal;
        break;

      case 1:
        console.log('情况1');
        newVal = oldVal.toUpperCase();
        break;

      case 2:
        console.log('情况2');
        newVal = oldVal.toLowerCase();
        break;

      case 3:
        console.log('情况3');
        newVal = oldVal;
        break;
    }

    console.log('处理后的值', oldVal, newVal);
    return newVal;
  },

  /**
   * 设置选中行
   * @param {*} tableDate(表格数据)
   * @param {*} checkedRowNum(被选中的行号)
   */
  setCheckedCol: function setCheckedCol(tableDate, checkedRowNum) {
    tableDate.checkedRow = checkedRowNum;
    var obj = {
      tableId: tableDate.id,
      checkedRow: checkedRowNum
    };
    var json = JSON.stringify(obj);
    console.log('将行号传递给安卓：' + checkedRowNum);
    window.AutelJniCall.SetParam('tableSel', json);
  }
});
