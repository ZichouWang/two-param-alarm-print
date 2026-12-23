package com.leyutek.nibpmonitor.tool;

/**
 * @author SZLY(COPYRIGHT 2018 - 2020 SZLY. All rights reserved.)
 * @abstract 对数据进行打包解包
 * @version V1.0.0
 * @date 2020/09/01
 */
public class PackUnpack {
    /**
     * 模块ID，分别是系统信息、心电、呼吸、体温、血氧和无创血压。
     */
    public static final int MODULE_SYS  = 0x01;
    public static final int MODULE_ECG  = 0x10;
    public static final int MODULE_RESP = 0x11;
    public static final int MODULE_TEMP = 0x12;
    public static final int MODULE_SPO2 = 0x13;
    public static final int MODULE_NIBP  = 0x14;

    /**
     * 体温数据 二级ID
     */
    public static final int DAT_TEMP_DATA = 0x02;

    /**
     * 血压数据 二级ID
     */
    public static final int DAT_NIBP_CUFPRE = 0x02;
    public static final int DAT_NIBP_END    = 0x03;
    public static final int DAT_NIBP_RSLT1  = 0x04;
    public static final int DAT_NIBP_RSLT2  = 0x05;

    /**
     * 呼吸数据 二级ID
     */
    public static final int DAT_RESP_WAVE = 0x02;
    public static final int DAT_RESP_RR   = 0x03;

    /**
     * 血氧数据 二级ID
     */
    public static final int DAT_SPO2_WAVE  = 0x02;
    public static final int DAT_SPO2_DATA  = 0x03;

    /**
     * 心电数据 二级ID 心电波形、导联信息、心率
     */
    public static final int DAT_ECG_WAVE = 0x02;
    public static final int DAT_ECG_LEAD = 0x03;
    public static final int DAT_ECG_HR   = 0x04;
    /**
     * sPackLen 数据包长度
     * sGotModID 获得正确的模块ID即为true，否则为false
     * sRestByte 剩余字节数
     */
    private static int sPackLen;
    private static boolean sGotModID;
    private static int sRestByte;

    /**
     * mPackBuf[0]:   modID（模块ID）
     * mPackBuf[1]:   dataHead（数据头）
     * mPackBuf[2]:   secID（二级ID）
     * mPackBuf[3-8]: data（6字节数据）
     * mPackBuf[9] :  checkSum（校验和）
     */
    private int[] mPackBuf = new int[10];

    /**
     * @method 类的构造函数，初始化该模块
     */
    public PackUnpack() {
        //模块ID、数据头、二级ID、数据及校验和均清零
        for (int i = 0; i < 10; i++) {
            mPackBuf[i] = 0;
        }
        //数据包的长度默认为0，获取到数据包ID标志默认为false，剩余的字节数默认为0
        sPackLen = 0;
        sGotModID = false;
        sRestByte = 0;
    }

    /**
     * @method 获取解包结果
     * @return mPackBuf 解包后的数据包
     */
    public int[] getUnpackResult() {
        return (mPackBuf);
    }

    /**
     * @method 对数据进行打包
     * @param packet 待打包的数据包
     */
    public void packData(int[] packet) {
       //模块ID必须在0x00-0x7F之间, packDin[0]为模块ID
        if (packet[0] < 0x80) {
            if (packet.length == 10) {
                 packWithCheckSum(packet);
            }
        }
    }

    /**
     * @method 对数据进行解包
     * @param data 接收的数据
     * @return findPack true - 获取到正确的数据包，同时解包成功
     */
    public boolean unpackData(int data) {
        boolean findPack = false;

        //已经接收到模块ID
        if (sGotModID) {
            //非模块ID（数据头、二级ID、数据、校验和）必须大于或等于0X80
            if (data >= 0x80) {
                //存储包括除模块ID之外的9个字节，因为第一个字节是模块ID
                mPackBuf[sPackLen] = data;
                sPackLen++; //包长递增
                sRestByte--; //剩余字节数递减

                //已经接收到完整的数据包
                if (sRestByte <= 0 && sPackLen == 10) {
                    //接收到完整数据包后尝试解包
                    findPack = unpackWithCheckSum(mPackBuf);
                    //清除获取到模块ID标志，即重新判断下一个数据包
                    sGotModID = false;
                }
            } else {
                sGotModID = false;
            }
        } else if (data < 0x80) {
            //如果当前的数据小于0x80，将其视为模块ID
            sRestByte = 9; //包剩余字节为9
            sPackLen = 1; //当前包长为1
            mPackBuf[0] = data;//数据包的模块ID
            sGotModID = true; //表示已经接收到模块ID
        }
        return findPack; //如果获取到完整的数据包，并解包成功，findPack为true，否则为false
    }

    /**
     * @method 带校验和的数据打包
     * @param packet 待打包的数据包（输入参数），打包好的数据包（输出参数）
     */
    private void packWithCheckSum(int[] packet) {
        int dataHead; //数据头，位于模块ID之后
        int checkSum; //校验和，数据包的最后一个字节

        checkSum = packet[0]; //取出模块ID，赋值给校验和
        dataHead = 0; //数据头清零

        for (int i = 8; i > 1; i--) {
            dataHead <<= 1; //数据头左移
            packet[i] = ((packet[i - 1]) | 0x80); //最高位置为1
            checkSum += packet[i]; //数据加到校验和
            dataHead |= (((packet[i - 1]) & 0x80) >> 7); //取出原始数据的最高位，与dataHead相或
        }
        packet[1] = (dataHead | (0x80)); //数据头的最高位也要置为1
        checkSum += packet[1]; //将数据头加到校验和
        packet[9] = ((checkSum | 0x80) & 0x0ff); //校验和的最高位也要置为1
    }

    /**
     * @method 带校验和的数据解包
     * @param packet 待解包的数据包（输入参数），解包之后的数据包（输出参数）
     * @return true - 解包成功，false - 解包不成功
     */
    private boolean unpackWithCheckSum(int[] packet) {
        int dataHead; //数据头，位于模块ID之后
        int checkSum; //校验和，数据包的最后一个字节

        checkSum = packet[0]; //取出模块ID，加到校验和
        dataHead = packet[1]; //取出数据头，赋给dataHead
        checkSum += dataHead; //将数据头加到校验和

        for (int i = 1; i < 8; i++) {
            checkSum += packet[i + 1]; //将数据依次加到校验和
            packet[i] = ((packet[i + 1] & 0x7F) | ((dataHead & 0x01) << 7)); //还原二级ID和数据
            dataHead >>= 1; //数据头右移一位
        }

        return (checkSum & 0x7F) == ((packet[9]) & 0x7F);
    }
}
